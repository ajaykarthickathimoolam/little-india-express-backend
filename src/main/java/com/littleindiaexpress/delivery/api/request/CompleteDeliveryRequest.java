package com.littleindiaexpress.delivery.api.request;

public record CompleteDeliveryRequest(
        String otp,
        /** Required true for COD: driver confirms cash was received before handover. */
        Boolean cashCollected
) {
}
