package com.littleindiaexpress.delivery.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record DeliveryResponse(
        UUID deliveryId,
        UUID orderId,
        String orderNumber,
        UUID fulfilmentId,
        String status,
        UUID driverUserId,
        String driverName,
        String failureReason,
        String paymentMethod,
        boolean codOtpRequired,
        boolean codOtpSent,
        boolean codOtpEmailed,
        /** Dev/local only: present after dispatch/resend when SMTP is off. Never set when OTP was emailed. */
        String codOtpCode,
        Instant codOtpExpiresAt,
        Instant createdAt,
        Instant updatedAt,
        Instant assignedAt,
        Instant dispatchedAt,
        Instant completedAt,
        Address address,
        List<Attempt> attempts
) {

    public record Address(
            String recipientName,
            String phone,
            String line1,
            String line2,
            String city,
            String region,
            String postalCode
    ) {
    }

    public record Attempt(String outcome, String note, Instant attemptedAt) {
    }
}
