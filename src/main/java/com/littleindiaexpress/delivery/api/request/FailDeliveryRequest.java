package com.littleindiaexpress.delivery.api.request;

import jakarta.validation.constraints.Size;

public record FailDeliveryRequest(@Size(max = 255) String reason) {
}
