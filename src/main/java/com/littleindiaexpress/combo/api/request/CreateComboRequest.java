package com.littleindiaexpress.combo.api.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateComboRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 40) String sku,
        @Size(max = 60) String packLabel,
        @NotEmpty List<@Valid ComboItemRequest> items,
        @Positive @Max(100_000_00) long amountMinor,
        @Positive @Max(100_000_00) Long compareAtMinor,
        @Min(1) int stockOnHand,
        @Min(0) Integer safetyStock
) {
}
