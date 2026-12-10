package com.littleindiaexpress.identity.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidEmailException extends BusinessException {

    public InvalidEmailException() {
        super("INVALID_EMAIL", "Enter a valid email address");
    }
}
