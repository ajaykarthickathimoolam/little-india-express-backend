package com.littleindiaexpress.delivery.api.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignDriverRequest(@NotNull UUID driverUserId) {
}
