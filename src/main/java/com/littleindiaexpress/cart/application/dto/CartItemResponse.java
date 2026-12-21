package com.littleindiaexpress.cart.application.dto;

import java.util.UUID;

/** {@code issue} is null when the line can be checked out: UNAVAILABLE, NO_PRICE, OUT_OF_STOCK or NOT_ENOUGH_STOCK. */
public record CartItemResponse(
        UUID variantId,
        UUID productId,
        String productName,
        String label,
        String sku,
        String imageUrl,
        int quantity,
        Long unitPriceMinor,
        Long compareAtMinor,
        Long lineTotalMinor,
        Integer availableQuantity,
        String issue
) {
}
