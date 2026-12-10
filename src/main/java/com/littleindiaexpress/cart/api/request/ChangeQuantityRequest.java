package com.littleindiaexpress.cart.api.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record ChangeQuantityRequest(@NotNull @PositiveOrZero @Max(50) Integer quantity) {
}
