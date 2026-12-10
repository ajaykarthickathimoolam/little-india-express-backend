package com.littleindiaexpress.inventory.domain.exception;

import com.littleindiaexpress.inventory.domain.model.Quantity;
import com.littleindiaexpress.inventory.domain.model.VariantId;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class InsufficientStockException extends BusinessException {

    public InsufficientStockException(VariantId variantId, Quantity requested, Quantity available) {
        super(
                "INSUFFICIENT_STOCK",
                "Variant " + variantId.value() + " has " + available.value()
                        + " available, requested " + requested.value()
        );
    }
}
