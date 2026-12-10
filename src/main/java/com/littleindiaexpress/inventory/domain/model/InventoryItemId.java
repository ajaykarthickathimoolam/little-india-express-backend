package com.littleindiaexpress.inventory.domain.model;

import java.util.UUID;

public record InventoryItemId(UUID value) {

    public InventoryItemId {
        if (value == null) {
            throw new IllegalArgumentException("Inventory item id is required");
        }
    }
}
