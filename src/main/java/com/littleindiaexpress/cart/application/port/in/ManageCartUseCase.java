package com.littleindiaexpress.cart.application.port.in;

import com.littleindiaexpress.cart.application.dto.CartResponse;

import java.util.UUID;

public interface ManageCartUseCase {

    CartResponse view(UUID userId);

    CartResponse addItem(UUID userId, UUID variantId, int quantity);

    CartResponse changeQuantity(UUID userId, UUID variantId, int quantity);

    CartResponse removeItem(UUID userId, UUID variantId);
}
