package com.littleindiaexpress.inventory.application.dto;

import java.util.UUID;

public record ReservationResponse(
        UUID reservationId,
        UUID variantId,
        int quantity,
        int availableQuantity,
        String status
) {
}
