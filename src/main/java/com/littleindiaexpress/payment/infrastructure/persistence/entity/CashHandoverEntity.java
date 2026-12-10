package com.littleindiaexpress.payment.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "payment", name = "cash_handovers")
public class CashHandoverEntity {

    @Id
    private UUID id;

    @Column(name = "payment_id", nullable = false, unique = true)
    private UUID paymentId;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "handed_over_by", nullable = false)
    private UUID handedOverBy;

    @Column(name = "received_by", nullable = false, length = 120)
    private String receivedBy;

    @Column(name = "handed_over_at", nullable = false)
    private Instant handedOverAt;

    protected CashHandoverEntity() {
    }

    public CashHandoverEntity(
            UUID id,
            UUID paymentId,
            long amountMinor,
            String currency,
            UUID handedOverBy,
            String receivedBy,
            Instant handedOverAt
    ) {
        this.id = id;
        this.paymentId = paymentId;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.handedOverBy = handedOverBy;
        this.receivedBy = receivedBy;
        this.handedOverAt = handedOverAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public long getAmountMinor() {
        return amountMinor;
    }

    public String getCurrency() {
        return currency;
    }

    public UUID getHandedOverBy() {
        return handedOverBy;
    }

    public String getReceivedBy() {
        return receivedBy;
    }

    public Instant getHandedOverAt() {
        return handedOverAt;
    }
}
