package com.littleindiaexpress.fulfilment.domain.model;

import java.util.UUID;

public record FulfilmentLine(
        UUID id,
        UUID variantId,
        String sku,
        String productName,
        String variantLabel,
        int quantity,
        boolean picked
) {

    public FulfilmentLine markPicked() {
        return new FulfilmentLine(id, variantId, sku, productName, variantLabel, quantity, true);
    }
}
