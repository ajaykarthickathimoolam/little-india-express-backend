package com.littleindiaexpress.identity.domain.policy;

import com.littleindiaexpress.identity.domain.exception.WeakPasswordException;

public final class PasswordPolicy {

    public static final int MINIMUM_LENGTH = 8;

    public void check(String password) {
        if (password == null || password.length() < MINIMUM_LENGTH) {
            throw new WeakPasswordException();
        }
    }
}
