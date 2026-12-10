package com.littleindiaexpress.catalogue.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class ProductNotPublishableException extends BusinessException {

    public ProductNotPublishableException(String message) {
        super("PRODUCT_NOT_PUBLISHABLE", message);
    }
}
