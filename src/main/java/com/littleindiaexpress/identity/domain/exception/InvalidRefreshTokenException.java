package com.littleindiaexpress.identity.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidRefreshTokenException extends BusinessException {

    public InvalidRefreshTokenException() {
        super("UNAUTHORIZED", "Sign in again to continue");
    }
}
