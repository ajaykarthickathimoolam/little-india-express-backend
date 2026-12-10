package com.littleindiaexpress.payment.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HandOverCashRequest(
        @NotBlank @Size(max = 120) String receivedBy
) {
}
