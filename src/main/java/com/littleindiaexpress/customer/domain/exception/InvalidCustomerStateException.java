package com.littleindiaexpress.customer.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidCustomerStateException extends BusinessException {

    public InvalidCustomerStateException(String message) {
        super("INVALID_CUSTOMER", message);
    }
}
