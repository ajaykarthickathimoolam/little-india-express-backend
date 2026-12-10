package com.littleindiaexpress.identity.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeRoleRequest(
        @NotBlank @Size(max = 64) String roleName
) {
}
