package com.littleindiaexpress.pricing.application.service;

import com.littleindiaexpress.catalogue.application.port.in.FindVariantUseCase;
import com.littleindiaexpress.pricing.application.port.in.GetCurrentPricesUseCase;
import com.littleindiaexpress.pricing.application.port.in.PriceResponse;
import com.littleindiaexpress.pricing.application.port.in.SetPriceUseCase;
import com.littleindiaexpress.pricing.application.port.out.PriceRepository;
import com.littleindiaexpress.pricing.domain.exception.InvalidPriceException;
import com.littleindiaexpress.pricing.domain.model.VariantPrice;
import com.littleindiaexpress.pricing.domain.policy.PriceSchedule;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import com.littleindiaexpress.shared.kernel.domain.Money;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Service
public class PricingApplicationService implements GetCurrentPricesUseCase, SetPriceUseCase {

    private static final String DEFAULT_PRICE_LIST = "DEFAULT";

    private final PriceRepository prices;
    private final FindVariantUseCase variants;
    private final OutboxWriter outboxWriter;
    private final PriceSchedule schedule = new PriceSchedule();
    private final Clock clock;

    public PricingApplicationService(
            PriceRepository prices,
            FindVariantUseCase variants,
            OutboxWriter outboxWriter,
            Clock clock
    ) {
        this.prices = prices;
        this.variants = variants;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PriceResponse> currentPrices(Collection<UUID> variantIds) {
        if (variantIds.isEmpty()) {
            return List.of();
        }
        return prices.findOpenPrices(defaultPriceList(), variantIds).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public PriceResponse setPrice(UUID variantId, long amountMinor, Long compareAtMinor) {
        if (amountMinor <= 0) {
            throw new InvalidPriceException("Price must be greater than zero");
        }
        if (compareAtMinor != null && compareAtMinor <= amountMinor) {
            throw new InvalidPriceException("Compare-at price must be higher than the selling price");
        }
        if (variants.findVariant(variantId).isEmpty()) {
            throw new ResourceNotFoundException("Variant " + variantId + " was not found");
        }
        UUID priceListId = defaultPriceList();
        PriceSchedule.PriceChange change = schedule.change(
                prices.findOpenPrice(priceListId, variantId),
                UUID.randomUUID(),
                priceListId,
                variantId,
                Money.usd(amountMinor),
                compareAtMinor,
                clock.instant()
        );
        change.closed().ifPresent(prices::close);
        prices.insert(change.opened());
        outboxWriter.append(change.event(), "VariantPrice", variantId.toString());
        return toResponse(change.opened());
    }

    private UUID defaultPriceList() {
        return prices.findPriceListId(DEFAULT_PRICE_LIST)
                .orElseThrow(() -> new IllegalStateException("Price list " + DEFAULT_PRICE_LIST + " is not seeded"));
    }

    private PriceResponse toResponse(VariantPrice price) {
        return new PriceResponse(
                price.variantId(),
                price.price().amountMinor(),
                price.compareAtMinor(),
                price.price().currency(),
                price.effectiveFrom()
        );
    }
}
