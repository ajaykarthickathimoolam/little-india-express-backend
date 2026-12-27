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
        Long amountDueMinor,
        String currency,
        /** Handover OTP is required before every delivery can be marked delivered. */
        boolean codOtpRequired,
        /** COD only: driver must confirm cash was collected before mark delivered. */
        boolean cashCollectedRequired,
        boolean codOtpSent,
        boolean codOtpEmailed,
        boolean otpSmsSent,
        int otpAttemptsRemaining,
        int otpResendsRemaining,
        Instant otpResendAvailableAt,
        /** Only set when a store admin asks for a code to give the customer. Drivers never receive it. */
        String codOtpCode,
        Instant codOtpExpiresAt,
        Instant createdAt,
        Instant updatedAt,
        Instant assignedAt,
        Instant dispatchedAt,
        Instant completedAt,
        Address address,
        List<Line> lines,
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

    public record Line(
            String productName,
            String variantLabel,
            String sku,
            int quantity
    ) {
    }

    public record Attempt(String outcome, String note, Instant attemptedAt) {
    }
}
