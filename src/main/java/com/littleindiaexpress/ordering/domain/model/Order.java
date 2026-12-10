package com.littleindiaexpress.ordering.domain.model;

import com.littleindiaexpress.ordering.domain.exception.InvalidOrderStateException;
import com.littleindiaexpress.ordering.domain.policy.CancellationPolicy;
import com.littleindiaexpress.ordering.domain.policy.OrderPlacementPolicy;
import com.littleindiaexpress.shared.kernel.domain.Money;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class Order {

    private static final OrderPlacementPolicy PLACEMENT = new OrderPlacementPolicy();
    private static final CancellationPolicy CANCELLATION = new CancellationPolicy();

    private final UUID id;
    private final String orderNumber;
    private final UUID customerId;
    private final UUID userId;
    private final List<OrderLine> lines;
    private final Money subtotal;
    private final Money total;
    private final DeliverySnapshot delivery;
    private final String idempotencyKey;
    private final Long version;
    private final Instant placedAt;
    private OrderStatus status;
    private Instant updatedAt;

    private Order(
            UUID id,
            String orderNumber,
            UUID customerId,
            UUID userId,
            OrderStatus status,
            List<OrderLine> lines,
            Money subtotal,
            Money total,
            DeliverySnapshot delivery,
            String idempotencyKey,
            Long version,
            Instant placedAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.orderNumber = orderNumber;
        this.customerId = customerId;
        this.userId = userId;
        this.status = status;
        this.lines = List.copyOf(lines);
        this.subtotal = subtotal;
        this.total = total;
        this.delivery = delivery;
        this.idempotencyKey = idempotencyKey;
        this.version = version;
        this.placedAt = placedAt;
        this.updatedAt = updatedAt;
    }

    public static Order place(
            UUID id,
            String orderNumber,
            UUID customerId,
            UUID userId,
            List<OrderLine> lines,
            DeliverySnapshot delivery,
            String idempotencyKey,
            Instant now
    ) {
        PLACEMENT.assertPlaceable(lines);
        if (delivery == null) {
            throw new InvalidOrderStateException("A delivery address is required");
        }
        Money subtotal = lines.stream().map(OrderLine::lineTotal).reduce(Money.zero(), Money::plus);
        return new Order(
                id,
                orderNumber,
                customerId,
                userId,
                OrderStatus.PLACED,
                lines,
                subtotal,
                subtotal,
                delivery,
                idempotencyKey,
                null,
                now,
                now
        );
    }

    public static Order restore(
            UUID id,
            String orderNumber,
            UUID customerId,
            UUID userId,
            OrderStatus status,
            List<OrderLine> lines,
            Money subtotal,
            Money total,
            DeliverySnapshot delivery,
            String idempotencyKey,
            Long version,
            Instant placedAt,
            Instant updatedAt
    ) {
        return new Order(id, orderNumber, customerId, userId, status, lines, subtotal, total, delivery,
                idempotencyKey, version, placedAt, updatedAt);
    }

    public OrderStatusChange placement() {
        return new OrderStatusChange(UUID.randomUUID(), id, null, OrderStatus.PLACED, "Order placed", userId, placedAt);
    }

    public OrderStatusChange confirm(OrderActor actor, Instant now) {
        if (!actor.staff()) {
            throw new InvalidOrderStateException("Only store staff can confirm an order");
        }
        if (status != OrderStatus.PLACED) {
            throw new InvalidOrderStateException("Only a placed order can be confirmed. This one is " + describe(status));
        }
        return moveTo(OrderStatus.CONFIRMED, "Confirmed by the store", actor, now);
    }

    public OrderStatusChange cancel(OrderActor actor, String reason, Instant now) {
        CANCELLATION.assertCancellable(status, actor);
        String why = reason == null || reason.isBlank()
                ? (actor.staff() ? "Cancelled by the store" : "Cancelled by the customer")
                : reason.trim();
        return moveTo(OrderStatus.CANCELLED, why, actor, now);
    }

    private OrderStatusChange moveTo(OrderStatus next, String reason, OrderActor actor, Instant now) {
        OrderStatus previous = status;
        status = next;
        updatedAt = now;
        return new OrderStatusChange(UUID.randomUUID(), id, previous, next, reason, actor.userId(), now);
    }

    private static String describe(OrderStatus status) {
        return status.name().toLowerCase();
    }

    public UUID id() {
        return id;
    }

    public String orderNumber() {
        return orderNumber;
    }

    public UUID customerId() {
        return customerId;
    }

    public UUID userId() {
        return userId;
    }

    public OrderStatus status() {
        return status;
    }

    public List<OrderLine> lines() {
        return lines;
    }

    public Money subtotal() {
        return subtotal;
    }

    public Money total() {
        return total;
    }

    public DeliverySnapshot delivery() {
        return delivery;
    }

    public String idempotencyKey() {
        return idempotencyKey;
    }

    public Long version() {
        return version;
    }

    public Instant placedAt() {
        return placedAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
