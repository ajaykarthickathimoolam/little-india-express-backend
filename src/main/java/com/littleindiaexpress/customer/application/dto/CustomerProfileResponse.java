package com.littleindiaexpress.customer.application.dto;

import java.util.UUID;

public record CustomerProfileResponse(
        UUID customerId,
        UUID userId,
        String fullName,
        String email,
        String phone
) {
}
