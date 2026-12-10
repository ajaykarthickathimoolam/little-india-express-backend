package com.littleindiaexpress.identity.domain.model;

import com.littleindiaexpress.identity.domain.exception.InvalidEmailException;

public record EmailAddress(String value) {

    public EmailAddress {
        if (value == null || !value.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new InvalidEmailException();
        }
    }

    public static EmailAddress of(String raw) {
        if (raw == null) {
            throw new InvalidEmailException();
        }
        return new EmailAddress(raw.trim().toLowerCase());
    }
}
