package com.littleindiaexpress.pricing.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidOfferException extends BusinessException {

    public InvalidOfferException(String message) {
        super("INVALID_OFFER", message);
    }
}
