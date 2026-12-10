package com.littleindiaexpress.inventory.domain.exception;

import com.littleindiaexpress.inventory.domain.model.VariantId;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class StockItemAlreadyExistsException extends BusinessException {

    public StockItemAlreadyExistsException(VariantId variantId) {
        super("STOCK_ITEM_EXISTS", "Stock already exists for variant " + variantId.value());
    }
}
