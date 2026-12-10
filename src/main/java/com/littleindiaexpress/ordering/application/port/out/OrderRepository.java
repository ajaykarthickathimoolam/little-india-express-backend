package com.littleindiaexpress.ordering.application.port.out;

import com.littleindiaexpress.ordering.domain.model.Order;
import com.littleindiaexpress.ordering.domain.model.OrderStatus;
import com.littleindiaexpress.ordering.domain.model.OrderStatusChange;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository {

    String nextOrderNumber();

    void insert(Order order);

    /** Saves a status change. Fails with an optimistic lock error if someone else changed the order first. */
    void updateStatus(Order order);

    Optional<Order> findById(UUID orderId);

    Optional<Order> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);

    List<Order> findByUserId(UUID userId);

    List<Order> findRecent(OrderStatus status, int limit);

    void appendHistory(OrderStatusChange change);

    List<OrderStatusChange> history(UUID orderId);
}
