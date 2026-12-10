package com.littleindiaexpress.cart.domain.model;

import java.time.Instant;
import java.util.UUID;

public record CartItem(UUID id, UUID variantId, int quantity, Instant addedAt) {

    public CartItem withQuantity(int newQuantity) {
        return new CartItem(id, variantId, newQuantity, addedAt);
    }
}
