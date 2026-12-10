package com.littleindiaexpress.inventory.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidInventoryStateException extends BusinessException {

    public InvalidInventoryStateException(String message) {
        super("INVALID_INVENTORY", message);
    }
}
