package com.littleindiaexpress.ordering.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record PlaceOrderRequest(
        @NotNull UUID addressId,
        @NotBlank @Size(max = 128) String idempotencyKey,
        @NotBlank @Size(max = 16) String paymentMethod
) {
}
