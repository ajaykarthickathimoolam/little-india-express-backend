package com.littleindiaexpress.pricing.domain.policy;

import com.littleindiaexpress.pricing.domain.event.PriceChanged;
import com.littleindiaexpress.pricing.domain.exception.InvalidPriceException;
import com.littleindiaexpress.pricing.domain.model.VariantPrice;
import com.littleindiaexpress.shared.kernel.domain.Money;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public final class PriceSchedule {

    public PriceChange change(
            Optional<VariantPrice> current,
            UUID newPriceId,
            UUID priceListId,
            UUID variantId,
            Money amount,
            Instant now
    ) {
        if (current.isPresent() && current.get().price().equals(amount)) {
            throw new InvalidPriceException("The variant already has this price");
        }
        Optional<VariantPrice> closed = current.map(price -> price.closeAt(now));
        VariantPrice opened = new VariantPrice(newPriceId, priceListId, variantId, amount, now, null);
        PriceChanged event = new PriceChanged(
                UUID.randomUUID(),
                now,
                priceListId,
                variantId,
                current.map(price -> price.price().amountMinor()).orElse(null),
                amount.amountMinor(),
                amount.currency()
        );
        return new PriceChange(closed, opened, event);
    }

    public record PriceChange(Optional<VariantPrice> closed, VariantPrice opened, PriceChanged event) {
    }
}
