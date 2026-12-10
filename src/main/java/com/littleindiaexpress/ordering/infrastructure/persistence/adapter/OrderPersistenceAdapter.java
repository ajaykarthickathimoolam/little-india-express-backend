package com.littleindiaexpress.ordering.infrastructure.persistence.adapter;

import com.littleindiaexpress.ordering.application.port.out.OrderRepository;
import com.littleindiaexpress.ordering.domain.model.DeliverySnapshot;
import com.littleindiaexpress.ordering.domain.model.Order;
import com.littleindiaexpress.ordering.domain.model.OrderLine;
import com.littleindiaexpress.ordering.domain.model.OrderStatus;
import com.littleindiaexpress.ordering.domain.model.OrderStatusChange;
import com.littleindiaexpress.ordering.infrastructure.persistence.entity.OrderEntity;
import com.littleindiaexpress.ordering.infrastructure.persistence.entity.OrderLineEntity;
import com.littleindiaexpress.ordering.infrastructure.persistence.entity.OrderStatusHistoryEntity;
import com.littleindiaexpress.ordering.infrastructure.persistence.repository.OrderJpaRepository;
import com.littleindiaexpress.ordering.infrastructure.persistence.repository.OrderLineJpaRepository;
import com.littleindiaexpress.ordering.infrastructure.persistence.repository.OrderStatusHistoryJpaRepository;
import com.littleindiaexpress.shared.kernel.domain.Money;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class OrderPersistenceAdapter implements OrderRepository {

    private final OrderJpaRepository orders;
    private final OrderLineJpaRepository lines;
    private final OrderStatusHistoryJpaRepository history;

    public OrderPersistenceAdapter(
            OrderJpaRepository orders,
            OrderLineJpaRepository lines,
            OrderStatusHistoryJpaRepository history
    ) {
        this.orders = orders;
        this.lines = lines;
        this.history = history;
    }

    @Override
    public String nextOrderNumber() {
        return "LIE-" + orders.nextOrderNumber();
    }

    @Override
    public void insert(Order order) {
        DeliverySnapshot delivery = order.delivery();
        orders.save(new OrderEntity(
                order.id(),
                order.orderNumber(),
                order.customerId(),
                order.userId(),
                order.status(),
                order.subtotal().amountMinor(),
                order.total().amountMinor(),
                order.total().currency(),
                delivery.recipientName(),
                delivery.phone(),
                delivery.line1(),
                delivery.line2(),
                delivery.city(),
                delivery.region(),
                delivery.postalCode(),
                order.idempotencyKey(),
                order.placedAt(),
                order.updatedAt()
        ));
        lines.saveAll(order.lines().stream()
                .map(line -> new OrderLineEntity(
                        line.id(),
                        order.id(),
                        line.lineNumber(),
                        line.variantId(),
                        line.sku(),
                        line.productName(),
                        line.variantLabel(),
                        line.unitPrice().amountMinor(),
                        line.quantity(),
                        line.lineTotal().amountMinor(),
                        line.reservationId()
                ))
                .toList());
    }

    @Override
    public void updateStatus(Order order) {
        OrderEntity entity = orders.findById(order.id())
                .orElseThrow(() -> new IllegalStateException("Order " + order.id() + " disappeared"));
        if (!entity.getVersion().equals(order.version())) {
            throw new OptimisticLockingFailureException("Order " + order.id() + " was changed by someone else");
        }
        entity.changeStatus(order.status(), order.updatedAt());
        orders.flush();
    }

    @Override
    public Optional<Order> findById(UUID orderId) {
        return orders.findById(orderId).map(entity -> withLines(List.of(entity)).get(0));
    }

    @Override
    public Optional<Order> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey) {
        return orders.findByUserIdAndIdempotencyKey(userId, idempotencyKey)
                .map(entity -> withLines(List.of(entity)).get(0));
    }

    @Override
    public List<Order> findByUserId(UUID userId) {
        return withLines(orders.findByUserIdOrderByPlacedAtDesc(userId));
    }

    @Override
    public List<Order> findRecent(OrderStatus status, int limit) {
        List<OrderEntity> entities = status == null
                ? orders.findAllByOrderByPlacedAtDesc(Limit.of(limit))
                : orders.findByStatusOrderByPlacedAtDesc(status, Limit.of(limit));
        return withLines(entities);
    }

    @Override
    public void appendHistory(OrderStatusChange change) {
        history.save(new OrderStatusHistoryEntity(
                change.id(),
                change.orderId(),
                change.from(),
                change.to(),
                change.reason(),
                change.changedBy(),
                change.changedAt()
        ));
    }

    @Override
    public List<OrderStatusChange> history(UUID orderId) {
        return history.findByOrderIdOrderByChangedAtAsc(orderId).stream()
                .map(entity -> new OrderStatusChange(
                        entity.getId(),
                        entity.getOrderId(),
                        entity.getFromStatus(),
                        entity.getToStatus(),
                        entity.getReason(),
                        entity.getChangedBy(),
                        entity.getChangedAt()
                ))
                .toList();
    }

    private List<Order> withLines(List<OrderEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<OrderLine>> byOrder = lines
                .findByOrderIdInOrderByLineNumberAsc(entities.stream().map(OrderEntity::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(OrderLineEntity::getOrderId, Collectors.mapping(this::toDomain, Collectors.toList())));
        return entities.stream().map(entity -> toDomain(entity, byOrder.getOrDefault(entity.getId(), List.of()))).toList();
    }

    private Order toDomain(OrderEntity entity, List<OrderLine> orderLines) {
        return Order.restore(
                entity.getId(),
                entity.getOrderNumber(),
                entity.getCustomerId(),
                entity.getUserId(),
                entity.getStatus(),
                orderLines,
                new Money(entity.getSubtotalMinor(), entity.getCurrency()),
                new Money(entity.getTotalMinor(), entity.getCurrency()),
                new DeliverySnapshot(
                        entity.getRecipientName(),
                        entity.getRecipientPhone(),
                        entity.getAddressLine1(),
                        entity.getAddressLine2(),
                        entity.getAddressCity(),
                        entity.getAddressRegion(),
                        entity.getAddressPostalCode()
                ),
                entity.getIdempotencyKey(),
                entity.getVersion(),
                entity.getPlacedAt(),
                entity.getUpdatedAt()
        );
    }

    private OrderLine toDomain(OrderLineEntity entity) {
        return new OrderLine(
                entity.getId(),
                entity.getLineNumber(),
                entity.getVariantId(),
                entity.getSku(),
                entity.getProductName(),
                entity.getVariantLabel(),
                Money.usd(entity.getUnitPriceMinor()),
                entity.getQuantity(),
                Money.usd(entity.getLineTotalMinor()),
                entity.getReservationId()
        );
    }
}
