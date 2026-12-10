package com.littleindiaexpress.ordering.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class CheckoutException extends BusinessException {

    private CheckoutException(String code, String message) {
        super(code, message);
    }

    public static CheckoutException emptyCart() {
        return new CheckoutException("CART_EMPTY", "Your cart is empty");
    }

    public static CheckoutException unavailable(String productName) {
        return new CheckoutException("PRODUCT_UNAVAILABLE", productName + " is no longer on sale. Remove it to continue.");
    }

    public static CheckoutException noPrice(String productName) {
        return new CheckoutException("PRICE_MISSING", productName + " has no price yet. Remove it to continue.");
    }

    public static CheckoutException notEnoughStock(String productName, int available) {
        String message = available <= 0
                ? productName + " is out of stock. Remove it to continue."
                : "Only " + available + " of " + productName + " left. Lower the quantity to continue.";
        return new CheckoutException("INSUFFICIENT_STOCK", message);
    }
}
