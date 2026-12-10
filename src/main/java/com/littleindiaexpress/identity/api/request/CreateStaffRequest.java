package com.littleindiaexpress.identity.api.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateStaffRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank String password,
        @NotBlank @Size(max = 64) String roleName
) {
}
