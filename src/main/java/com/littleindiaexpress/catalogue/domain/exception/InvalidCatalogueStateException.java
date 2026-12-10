package com.littleindiaexpress.catalogue.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InvalidCatalogueStateException extends BusinessException {

    public InvalidCatalogueStateException(String message) {
        super("INVALID_CATALOGUE_STATE", message);
    }
}
