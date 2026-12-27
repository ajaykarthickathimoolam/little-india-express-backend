package com.littleindiaexpress.pricing.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "pricing", name = "variant_prices")
public class VariantPriceEntity {

    @Id
    private UUID id;

    @Column(name = "price_list_id", nullable = false)
    private UUID priceListId;

    @Column(name = "variant_id", nullable = false)
    private UUID variantId;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(name = "compare_at_minor")
    private Long compareAtMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @Column(name = "effective_to")
    private Instant effectiveTo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected VariantPriceEntity() {
    }

    public VariantPriceEntity(
            UUID id,
            UUID priceListId,
            UUID variantId,
            long amountMinor,
            Long compareAtMinor,
            String currency,
            Instant effectiveFrom,
            Instant effectiveTo,
            Instant createdAt
    ) {
        this.id = id;
        this.priceListId = priceListId;
        this.variantId = variantId;
        this.amountMinor = amountMinor;
        this.compareAtMinor = compareAtMinor;
        this.currency = currency;
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPriceListId() {
        return priceListId;
    }

    public UUID getVariantId() {
        return variantId;
    }

    public long getAmountMinor() {
        return amountMinor;
    }

    public Long getCompareAtMinor() {
        return compareAtMinor;
    }

    public String getCurrency() {
        return currency;
    }

    public Instant getEffectiveFrom() {
        return effectiveFrom;
    }

    public Instant getEffectiveTo() {
        return effectiveTo;
    }
}
