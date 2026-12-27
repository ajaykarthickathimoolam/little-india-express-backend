package com.littleindiaexpress.ordering.application.service;

import com.littleindiaexpress.cart.application.port.in.CartContentsUseCase;
import com.littleindiaexpress.cart.application.port.in.CartLine;
import com.littleindiaexpress.catalogue.application.port.in.FindVariantUseCase;
import com.littleindiaexpress.catalogue.application.port.in.VariantSummary;
import com.littleindiaexpress.customer.application.port.in.DeliveryAddress;
import com.littleindiaexpress.customer.application.port.in.FindDeliveryAddressUseCase;
import com.littleindiaexpress.inventory.application.port.in.ManageReservationUseCase;
import com.littleindiaexpress.inventory.application.port.in.StockLevelsUseCase;
import com.littleindiaexpress.ordering.application.command.PlaceOrderCommand;
import com.littleindiaexpress.ordering.application.dto.OrderResponse;
import com.littleindiaexpress.ordering.application.dto.OrderSummaryResponse;
import com.littleindiaexpress.ordering.application.port.in.AdminOrdersUseCase;
import com.littleindiaexpress.ordering.application.port.in.CustomerOrdersUseCase;
import com.littleindiaexpress.ordering.application.port.in.FindOrderUseCase;
import com.littleindiaexpress.ordering.application.port.in.OrderSnapshot;
import com.littleindiaexpress.ordering.application.port.in.PlaceOrderUseCase;
import com.littleindiaexpress.ordering.application.port.out.OrderRepository;
import com.littleindiaexpress.ordering.domain.event.OrderPlaced;
import com.littleindiaexpress.ordering.domain.event.OrderStatusChanged;
import com.littleindiaexpress.ordering.domain.exception.CheckoutException;
import com.littleindiaexpress.ordering.domain.model.DeliverySnapshot;
import com.littleindiaexpress.ordering.domain.model.Order;
import com.littleindiaexpress.ordering.domain.model.OrderActor;
import com.littleindiaexpress.ordering.domain.model.OrderLine;
import com.littleindiaexpress.ordering.domain.model.OrderStatus;
import com.littleindiaexpress.ordering.domain.model.OrderStatusChange;
import com.littleindiaexpress.payment.application.port.in.CreatePaymentUseCase;
import com.littleindiaexpress.pricing.application.port.in.GetCurrentPricesUseCase;
import com.littleindiaexpress.pricing.application.port.in.PriceResponse;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import com.littleindiaexpress.shared.kernel.domain.Money;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OrderingApplicationService
        implements PlaceOrderUseCase, CustomerOrdersUseCase, AdminOrdersUseCase, FindOrderUseCase {

    private final OrderRepository orders;
    private final CartContentsUseCase cart;
    private final FindDeliveryAddressUseCase addresses;
    private final FindVariantUseCase variants;
    private final GetCurrentPricesUseCase prices;
    private final StockLevelsUseCase stockLevels;
    private final ManageReservationUseCase reservations;
    private final CreatePaymentUseCase payments;
    private final OutboxWriter outboxWriter;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public OrderingApplicationService(
            OrderRepository orders,
            CartContentsUseCase cart,
            FindDeliveryAddressUseCase addresses,
            FindVariantUseCase variants,
            GetCurrentPricesUseCase prices,
            StockLevelsUseCase stockLevels,
            ManageReservationUseCase reservations,
            CreatePaymentUseCase payments,
            OutboxWriter outboxWriter,
            Clock clock,
            TransactionTemplate transactionTemplate
    ) {
        this.orders = orders;
        this.cart = cart;
        this.addresses = addresses;
        this.variants = variants;
        this.prices = prices;
        this.stockLevels = stockLevels;
        this.reservations = reservations;
        this.payments = payments;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public OrderResponse place(PlaceOrderCommand command) {
        return orders.findByUserIdAndIdempotencyKey(command.userId(), command.idempotencyKey())
                .map(this::toResponse)
                .orElseGet(() -> placeNew(command));
    }

    private OrderResponse placeNew(PlaceOrderCommand command) {
        try {
            return transactionTemplate.execute(status -> toResponse(placeInTransaction(command)));
        } catch (DataIntegrityViolationException exception) {
            return orders.findByUserIdAndIdempotencyKey(command.userId(), command.idempotencyKey())
                    .map(this::toResponse)
                    .orElseThrow(() -> exception);
        }
    }

    private Order placeInTransaction(PlaceOrderCommand command) {
        List<CartLine> cartLines = cart.contents(command.userId());
        if (cartLines.isEmpty()) {
            throw CheckoutException.emptyCart();
        }
        DeliveryAddress address = addresses.deliveryAddress(command.userId(), command.addressId());

        List<UUID> variantIds = cartLines.stream().map(CartLine::variantId).toList();
        Map<UUID, VariantSummary> summaries = variants.findVariants(variantIds).stream()
                .collect(Collectors.toMap(VariantSummary::variantId, Function.identity()));
        Map<UUID, PriceResponse> current = prices.currentPrices(variantIds).stream()
                .collect(Collectors.toMap(PriceResponse::variantId, Function.identity()));
        Map<UUID, Integer> available = stockLevels.availableQuantities(variantIds);

        for (CartLine line : cartLines) {
            VariantSummary variant = summaries.get(line.variantId());
            if (variant == null || !variant.isPublished()) {
                throw CheckoutException.unavailable(variant == null ? "An item in your cart" : variant.productName());
            }
            if (!current.containsKey(line.variantId())) {
                throw CheckoutException.noPrice(variant.productName());
            }
            int onShelf = available.getOrDefault(line.variantId(), 0);
            if (onShelf < line.quantity()) {
                throw CheckoutException.notEnoughStock(displayName(variant), onShelf);
            }
        }

        UUID orderId = UUID.randomUUID();
        List<OrderLine> lines = new ArrayList<>();
        int lineNumber = 1;
        for (CartLine line : cartLines) {
            VariantSummary variant = summaries.get(line.variantId());
            UUID reservationId = hold(orderId, variant, line.quantity());
            lines.add(OrderLine.of(
                    lineNumber++,
                    line.variantId(),
                    variant.sku(),
                    variant.productName(),
                    variant.label(),
                    Money.usd(current.get(line.variantId()).amountMinor()),
                    line.quantity(),
                    reservationId
            ));
        }

        Order order = Order.place(
                orderId,
                orders.nextOrderNumber(),
                address.customerId(),
                command.userId(),
                lines,
                new DeliverySnapshot(
                        address.recipientName(),
                        address.phone(),
                        address.line1(),
                        address.line2(),
                        address.city(),
                        address.region(),
                        address.postalCode()
                ),
                command.idempotencyKey(),
                clock.instant()
        );
        orders.insert(order);
        orders.appendHistory(order.placement());
        outboxWriter.append(OrderPlaced.of(order), "Order", order.id().toString());
        payments.createForOrder(
                order.id(),
                order.orderNumber(),
                order.total().amountMinor(),
                order.total().currency(),
                order.delivery().region(),
                command.paymentMethod()
        );
        cart.clear(command.userId());
        return order;
    }

    private UUID hold(UUID orderId, VariantSummary variant, int quantity) {
        try {
            return reservations.holdForOrder(variant.variantId(), quantity, "order:" + orderId + ":" + variant.variantId());
        } catch (BusinessException exception) {
            if ("INSUFFICIENT_STOCK".equals(exception.code()) || "NOT_FOUND".equals(exception.code())) {
                int left = stockLevels.availableQuantities(List.of(variant.variantId())).getOrDefault(variant.variantId(), 0);
                throw CheckoutException.notEnoughStock(displayName(variant), left);
            }
            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrderSnapshot> findOrder(UUID orderId) {
        return orders.findById(orderId).map(this::toSnapshot);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> myOrders(UUID userId) {
        return orders.findByUserId(userId).stream().map(this::toSummary).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse myOrder(UUID userId, UUID orderId) {
        return toResponse(requireOwnOrder(userId, orderId));
    }

    @Override
    @Transactional
    public OrderResponse cancelMine(UUID userId, UUID orderId) {
        Order order = requireOwnOrder(userId, orderId);
        return cancel(order, OrderActor.customer(userId), null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> recentOrders(String status, int limit) {
        return orders.findRecent(parseStatus(status), limit).stream().map(this::toSummary).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse order(UUID orderId) {
        return toResponse(requireOrder(orderId));
    }

    @Override
    @Transactional
    public OrderResponse confirm(UUID orderId, UUID staffUserId) {
        Order order = requireOrder(orderId);
        OrderStatusChange change = order.confirm(OrderActor.staff(staffUserId), clock.instant());
        record(order, change);
        return toResponse(order);
    }

    @Override
    @Transactional
    public OrderResponse cancel(UUID orderId, UUID staffUserId, String reason) {
        return cancel(requireOrder(orderId), OrderActor.staff(staffUserId), reason);
    }

    private OrderResponse cancel(Order order, OrderActor actor, String reason) {
        OrderStatusChange change = order.cancel(actor, reason, clock.instant());
        for (OrderLine line : order.lines()) {
            reservations.release(line.reservationId(), "Order " + order.orderNumber() + " cancelled");
        }
        record(order, change);
        return toResponse(order);
    }

    private void record(Order order, OrderStatusChange change) {
        orders.updateStatus(order);
        orders.appendHistory(change);
        outboxWriter.append(OrderStatusChanged.of(order.orderNumber(), change), "Order", order.id().toString());
    }

    private Order requireOrder(UUID orderId) {
        return orders.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + orderId + " was not found"));
    }

    /** Another shopper's order reads as not found, so order ids cannot be probed. */
    private Order requireOwnOrder(UUID userId, UUID orderId) {
        return orders.findById(orderId)
                .filter(order -> order.userId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Order " + orderId + " was not found"));
    }

    private static OrderStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return OrderStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("INVALID_STATUS_FILTER", "Unknown order status " + status);
        }
    }

    private static String displayName(VariantSummary variant) {
        return variant.productName() + " (" + variant.label() + ")";
    }

    private OrderSnapshot toSnapshot(Order order) {
        DeliverySnapshot delivery = order.delivery();
        return new OrderSnapshot(
                order.id(),
                order.orderNumber(),
                order.customerId(),
                order.userId(),
                order.status().name(),
                order.total().amountMinor(),
                order.total().currency(),
                new OrderSnapshot.Delivery(
                        delivery.recipientName(),
                        delivery.phone(),
                        delivery.line1(),
                        delivery.line2(),
                        delivery.city(),
                        delivery.region(),
                        delivery.postalCode()
                ),
                order.lines().stream()
                        .map(line -> new OrderSnapshot.Line(
                                line.variantId(),
                                line.sku(),
                                line.productName(),
                                line.variantLabel(),
                                line.quantity(),
                                line.lineTotal().amountMinor(),
                                line.reservationId()
                        ))
                        .toList()
        );
    }

    private OrderSummaryResponse toSummary(Order order) {
        return new OrderSummaryResponse(
                order.id(),
                order.orderNumber(),
                order.status().name(),
                order.placedAt(),
                order.delivery().recipientName(),
                order.lines().stream().mapToInt(OrderLine::quantity).sum(),
                order.total().amountMinor(),
                order.total().currency()
        );
    }

    private OrderResponse toResponse(Order order) {
        DeliverySnapshot delivery = order.delivery();
        return new OrderResponse(
                order.id(),
                order.orderNumber(),
                order.status().name(),
                order.placedAt(),
                order.updatedAt(),
                order.subtotal().amountMinor(),
                order.total().amountMinor(),
                order.total().currency(),
                new OrderResponse.Delivery(
                        delivery.recipientName(),
                        delivery.phone(),
                        delivery.line1(),
                        delivery.line2(),
                        delivery.city(),
                        delivery.region(),
                        delivery.postalCode()
                ),
                order.lines().stream()
                        .map(line -> new OrderResponse.Line(
                                line.variantId(),
                                line.sku(),
                                line.productName(),
                                line.variantLabel(),
                                line.unitPrice().amountMinor(),
                                line.quantity(),
                                line.lineTotal().amountMinor()
                        ))
                        .toList(),
                orders.history(order.id()).stream()
                        .map(change -> new OrderResponse.StatusChange(
                                change.from() == null ? null : change.from().name(),
                                change.to().name(),
                                change.reason(),
                                change.changedAt()
                        ))
                        .toList()
        );
    }
}
