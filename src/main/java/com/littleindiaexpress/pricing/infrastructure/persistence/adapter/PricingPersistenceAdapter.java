package com.littleindiaexpress.pricing.infrastructure.persistence.adapter;

import com.littleindiaexpress.pricing.application.port.out.PriceRepository;
import com.littleindiaexpress.pricing.domain.model.VariantPrice;
import com.littleindiaexpress.pricing.infrastructure.persistence.entity.PriceListEntity;
import com.littleindiaexpress.pricing.infrastructure.persistence.entity.VariantPriceEntity;
import com.littleindiaexpress.pricing.infrastructure.persistence.repository.PriceListJpaRepository;
import com.littleindiaexpress.pricing.infrastructure.persistence.repository.VariantPriceJpaRepository;
import com.littleindiaexpress.shared.kernel.domain.Money;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PricingPersistenceAdapter implements PriceRepository {

    private final PriceListJpaRepository priceLists;
    private final VariantPriceJpaRepository variantPrices;
    private final Clock clock;

    public PricingPersistenceAdapter(
            PriceListJpaRepository priceLists,
            VariantPriceJpaRepository variantPrices,
            Clock clock
    ) {
        this.priceLists = priceLists;
        this.variantPrices = variantPrices;
        this.clock = clock;
    }

    @Override
    public Optional<UUID> findPriceListId(String code) {
        return priceLists.findByCode(code).map(PriceListEntity::getId);
    }

    @Override
    public Optional<VariantPrice> findOpenPrice(UUID priceListId, UUID variantId) {
        return variantPrices.findByPriceListIdAndVariantIdAndEffectiveToIsNull(priceListId, variantId).map(this::toDomain);
    }

    @Override
    public List<VariantPrice> findOpenPrices(UUID priceListId, Collection<UUID> variantIds) {
        return variantPrices.findByPriceListIdAndVariantIdInAndEffectiveToIsNull(priceListId, variantIds).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public void close(VariantPrice closed) {
        if (variantPrices.close(closed.id(), closed.effectiveTo()) != 1) {
            throw new OptimisticLockingFailureException("Price " + closed.id() + " was changed by another update");
        }
    }

    @Override
    public void insert(VariantPrice opened) {
        variantPrices.saveAndFlush(new VariantPriceEntity(
                opened.id(),
                opened.priceListId(),
                opened.variantId(),
                opened.price().amountMinor(),
                opened.compareAtMinor(),
                opened.price().currency(),
                opened.effectiveFrom(),
                opened.effectiveTo(),
                clock.instant()
        ));
    }

    private VariantPrice toDomain(VariantPriceEntity entity) {
        return new VariantPrice(
                entity.getId(),
                entity.getPriceListId(),
                entity.getVariantId(),
                new Money(entity.getAmountMinor(), entity.getCurrency()),
                entity.getCompareAtMinor(),
                entity.getEffectiveFrom(),
                entity.getEffectiveTo()
        );
    }
}
