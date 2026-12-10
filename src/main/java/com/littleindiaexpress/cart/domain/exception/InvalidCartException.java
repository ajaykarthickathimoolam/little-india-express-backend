package com.littleindiaexpress.cart.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidCartException extends BusinessException {

    public InvalidCartException(String message) {
        super("INVALID_CART", message);
    }
}
