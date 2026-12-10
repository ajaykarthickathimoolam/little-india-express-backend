package com.littleindiaexpress.delivery.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Shopper-facing view of order + fulfilment + delivery progress. */
public record TrackingResponse(
        UUID orderId,
        String orderNumber,
        String orderStatus,
        String fulfilmentStatus,
        String deliveryStatus,
        String driverName,
        String currentStep,
        Address address,
        List<Step> timeline
) {

    public record Address(
            String recipientName,
            String line1,
            String line2,
            String city,
            String region,
            String postalCode
    ) {
    }

    public record Step(String code, String label, Instant at, boolean done) {
    }
}
