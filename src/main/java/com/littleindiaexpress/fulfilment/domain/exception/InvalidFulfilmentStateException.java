package com.littleindiaexpress.fulfilment.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidFulfilmentStateException extends BusinessException {

    public InvalidFulfilmentStateException(String message) {
        super("INVALID_FULFILMENT_STATE", message);
    }
}
