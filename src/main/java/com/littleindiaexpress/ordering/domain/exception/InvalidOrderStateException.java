package com.littleindiaexpress.ordering.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidOrderStateException extends BusinessException {

    public InvalidOrderStateException(String message) {
        super("INVALID_ORDER_STATE", message);
    }
}
