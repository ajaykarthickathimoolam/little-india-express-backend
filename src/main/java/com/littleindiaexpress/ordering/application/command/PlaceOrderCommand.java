package com.littleindiaexpress.ordering.application.command;

import java.util.UUID;

public record PlaceOrderCommand(UUID userId, UUID addressId, String idempotencyKey, String paymentMethod) {
}
