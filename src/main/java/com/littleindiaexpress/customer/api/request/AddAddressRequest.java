package com.littleindiaexpress.customer.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddAddressRequest(
        @NotBlank @Size(max = 160) String line1,
        @Size(max = 160) String line2,
        @NotBlank @Size(max = 80) String city,
        @NotBlank @Size(max = 80) String region,
        @NotBlank @Size(max = 20) String postalCode
) {
}
