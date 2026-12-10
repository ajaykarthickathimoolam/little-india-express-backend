package com.littleindiaexpress.delivery.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidDeliveryStateException extends BusinessException {

    public InvalidDeliveryStateException(String message) {
        super("INVALID_DELIVERY_STATE", message);
    }
}
