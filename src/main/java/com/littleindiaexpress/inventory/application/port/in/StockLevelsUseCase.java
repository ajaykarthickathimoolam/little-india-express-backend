package com.littleindiaexpress.inventory.application.port.in;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public interface StockLevelsUseCase {

    /** Sellable quantity per variant. Variants with no stock item are left out. */
    Map<UUID, Integer> availableQuantities(Collection<UUID> variantIds);
}
