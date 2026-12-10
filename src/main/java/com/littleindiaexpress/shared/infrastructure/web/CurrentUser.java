package com.littleindiaexpress.shared.infrastructure.web;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

public final class CurrentUser {

    private CurrentUser() {
    }

    public static UUID id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new BusinessException("UNAUTHORIZED", "Sign in is required");
        }
        return UUID.fromString(authentication.getName());
    }
}
