package com.littleindiaexpress.delivery.application.port.in;

import java.util.Optional;
import java.util.UUID;

public interface FindDeliveryUseCase {

    Optional<DeliverySnapshot> findByOrderId(UUID orderId);

    record DeliverySnapshot(UUID deliveryId, UUID orderId, String status, String driverName) {
    }
}
