package com.littleindiaexpress.delivery.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AssignDriverRequest(@NotBlank @Size(max = 120) String driverName) {
}
