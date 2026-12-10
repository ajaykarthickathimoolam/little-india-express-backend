package com.littleindiaexpress.cart.api.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record AddCartItemRequest(
        @NotNull UUID variantId,
        @NotNull @Positive @Max(50) Integer quantity
) {
}
