package com.littleindiaexpress.identity.application.port.in;

import java.util.UUID;

public record DeliveryDriverSummary(
        UUID userId,
        String email,
        String displayName
) {
}
