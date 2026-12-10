package com.littleindiaexpress.catalogue.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddVariantRequest(
        @NotBlank @Size(max = 40) String sku,
        @NotBlank @Size(max = 60) String label
) {
}
