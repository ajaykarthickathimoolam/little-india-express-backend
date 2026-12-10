package com.littleindiaexpress.identity.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class EmailAlreadyRegisteredException extends BusinessException {

    public EmailAlreadyRegisteredException(String email) {
        super("EMAIL_ALREADY_REGISTERED", "An account already exists for " + email);
    }
}
