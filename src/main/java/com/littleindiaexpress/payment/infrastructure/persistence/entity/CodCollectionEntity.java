package com.littleindiaexpress.payment.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "payment", name = "cod_collections")
public class CodCollectionEntity {

    @Id
    private UUID id;

    @Column(name = "payment_id", nullable = false, unique = true)
    private UUID paymentId;

    @Column(name = "delivery_id", nullable = false)
    private UUID deliveryId;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "collected_by")
    private UUID collectedBy;

    @Column(name = "collected_at", nullable = false)
    private Instant collectedAt;

    protected CodCollectionEntity() {
    }

    public CodCollectionEntity(
            UUID id,
            UUID paymentId,
            UUID deliveryId,
            long amountMinor,
            String currency,
            UUID collectedBy,
            Instant collectedAt
    ) {
        this.id = id;
        this.paymentId = paymentId;
        this.deliveryId = deliveryId;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.collectedBy = collectedBy;
        this.collectedAt = collectedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public UUID getDeliveryId() {
        return deliveryId;
    }

    public long getAmountMinor() {
        return amountMinor;
    }

    public String getCurrency() {
        return currency;
    }

    public UUID getCollectedBy() {
        return collectedBy;
    }

    public Instant getCollectedAt() {
        return collectedAt;
    }
}
