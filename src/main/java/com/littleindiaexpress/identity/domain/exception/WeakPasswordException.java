package com.littleindiaexpress.identity.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class WeakPasswordException extends BusinessException {

    public WeakPasswordException() {
        super("INVALID_PASSWORD", "Password must be at least 8 characters");
    }
}
