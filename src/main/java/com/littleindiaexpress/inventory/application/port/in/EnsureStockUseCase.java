package com.littleindiaexpress.inventory.application.port.in;

import java.util.UUID;

public interface EnsureStockUseCase {

    /** Creates opening stock when missing; ignores variants that already have a stock item. */
    void ensureStock(UUID variantId, int onHandQuantity, int safetyStockQuantity);
}
