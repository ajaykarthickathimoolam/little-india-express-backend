package com.littleindiaexpress.payment.api.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record ReconcileCodRequest(
        @Min(0) long actualMinor,
        @Size(max = 255) String note
) {
}
