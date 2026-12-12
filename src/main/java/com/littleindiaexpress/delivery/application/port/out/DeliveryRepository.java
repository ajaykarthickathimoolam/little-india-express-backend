package com.littleindiaexpress.delivery.application.port.out;

import com.littleindiaexpress.delivery.domain.model.Delivery;
import com.littleindiaexpress.delivery.domain.model.DeliveryAttempt;
import com.littleindiaexpress.delivery.domain.model.DeliveryStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeliveryRepository {

    void insert(Delivery delivery);

    void update(Delivery delivery);

    void appendAttempt(UUID deliveryId, DeliveryAttempt attempt);

    Optional<Delivery> findById(UUID deliveryId);

    Optional<Delivery> findByOrderId(UUID orderId);

    Optional<Delivery> findByFulfilmentId(UUID fulfilmentId);

    List<Delivery> findRecent(DeliveryStatus status, int limit);

    List<Delivery> findRecentForDriver(UUID driverUserId, DeliveryStatus status, int limit);
}
