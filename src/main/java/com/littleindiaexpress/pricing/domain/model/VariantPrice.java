package com.littleindiaexpress.pricing.domain.model;

import com.littleindiaexpress.pricing.domain.exception.InvalidPriceException;
import com.littleindiaexpress.shared.kernel.domain.Money;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record VariantPrice(
        UUID id,
        UUID priceListId,
        UUID variantId,
        Money price,
        Long compareAtMinor,
        Instant effectiveFrom,
        Instant effectiveTo
) {

    public VariantPrice {
        if (price.amountMinor() <= 0) {
            throw new InvalidPriceException("Price must be greater than zero");
        }
        if (compareAtMinor != null && compareAtMinor <= price.amountMinor()) {
            throw new InvalidPriceException("Compare-at price must be higher than the selling price");
        }
        if (effectiveTo != null && effectiveTo.isBefore(effectiveFrom)) {
            throw new InvalidPriceException("A price cannot end before it starts");
        }
    }

    public boolean isOpen() {
        return effectiveTo == null;
    }

    public boolean sameOffer(Money amount, Long nextCompareAtMinor) {
        return price.equals(amount) && Objects.equals(compareAtMinor, nextCompareAtMinor);
    }

    public VariantPrice closeAt(Instant end) {
        if (!isOpen()) {
            throw new InvalidPriceException("This price has already ended");
        }
        return new VariantPrice(id, priceListId, variantId, price, compareAtMinor, effectiveFrom, end);
    }
}
