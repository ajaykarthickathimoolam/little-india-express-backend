package com.littleindiaexpress.payment.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class CodNotAllowedException extends BusinessException {

    public CodNotAllowedException(String message) {
        super("COD_NOT_ALLOWED", message);
    }
}
