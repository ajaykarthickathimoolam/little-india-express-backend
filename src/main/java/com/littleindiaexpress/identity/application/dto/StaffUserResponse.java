package com.littleindiaexpress.identity.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StaffUserResponse(
        UUID userId,
        String email,
        String status,
        Instant createdAt,
        List<String> roles
) {
}
