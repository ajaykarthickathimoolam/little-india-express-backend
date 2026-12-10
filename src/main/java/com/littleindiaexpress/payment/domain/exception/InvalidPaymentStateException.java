package com.littleindiaexpress.payment.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidPaymentStateException extends BusinessException {

    public InvalidPaymentStateException(String message) {
        super("INVALID_PAYMENT_STATE", message);
    }
}
