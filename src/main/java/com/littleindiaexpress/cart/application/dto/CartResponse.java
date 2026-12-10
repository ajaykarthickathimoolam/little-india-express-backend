package com.littleindiaexpress.cart.application.dto;

import java.util.List;

/**
 * The basket as the shopper sees it now. Checkout prices it again, so these totals are an estimate.
 * {@code readyForCheckout} is false when any line has an issue or the cart is empty.
 */
public record CartResponse(
        List<CartItemResponse> items,
        int itemCount,
        long subtotalMinor,
        String currency,
        boolean readyForCheckout
) {
}
