package com.littleindiaexpress.catalogue.domain.exception;

import com.littleindiaexpress.catalogue.domain.model.Sku;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class SkuAlreadyExistsException extends BusinessException {

    public SkuAlreadyExistsException(Sku sku) {
        super("SKU_EXISTS", "SKU " + sku.value() + " is already used by another variant");
    }
}
