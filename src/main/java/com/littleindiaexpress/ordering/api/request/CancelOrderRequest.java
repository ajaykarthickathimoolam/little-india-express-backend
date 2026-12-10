package com.littleindiaexpress.ordering.api.request;

import jakarta.validation.constraints.Size;

public record CancelOrderRequest(@Size(max = 255) String reason) {
}
