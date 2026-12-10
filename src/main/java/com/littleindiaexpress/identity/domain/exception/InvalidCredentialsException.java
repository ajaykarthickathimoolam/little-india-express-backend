package com.littleindiaexpress.identity.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidCredentialsException extends BusinessException {

    public InvalidCredentialsException() {
        super("UNAUTHORIZED", "Email or password is incorrect");
    }
}
