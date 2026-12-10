package com.littleindiaexpress.pricing.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidPriceException extends BusinessException {

    public InvalidPriceException(String message) {
        super("INVALID_PRICE", message);
    }
}
