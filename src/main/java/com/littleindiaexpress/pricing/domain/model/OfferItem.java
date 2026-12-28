package com.littleindiaexpress.pricing.domain.model;

import com.littleindiaexpress.pricing.domain.exception.InvalidOfferException;

import java.util.UUID;

public record OfferItem(UUID productId, String title, int discountPercent) {

    public static final int MIN_DISCOUNT = 1;
    public static final int MAX_DISCOUNT = 90;

    public OfferItem {
        if (productId == null) {
            throw new InvalidOfferException("Choose a product for each offer");
        }
        if (title == null || title.isBlank()) {
            throw new InvalidOfferException("Each product offer needs a title");
        }
        title = title.trim();
        if (discountPercent < MIN_DISCOUNT || discountPercent > MAX_DISCOUNT) {
            throw new InvalidOfferException("Discount must be between 1% and 90%");
        }
    }

    /** Discounted price, rounded to the nearest cent and never below one cent. */
    public static long discounted(long amountMinor, int discountPercent) {
        long result = (amountMinor * (100 - discountPercent) + 50) / 100;
        return Math.max(1, Math.min(result, amountMinor - 1));
    }
}
