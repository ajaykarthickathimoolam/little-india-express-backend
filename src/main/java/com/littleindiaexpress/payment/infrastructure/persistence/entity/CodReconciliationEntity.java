package com.littleindiaexpress.payment.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "payment", name = "cod_reconciliations")
public class CodReconciliationEntity {

    @Id
    private UUID id;

    @Column(name = "payment_id", nullable = false, unique = true)
    private UUID paymentId;

    @Column(name = "expected_minor", nullable = false)
    private long expectedMinor;

    @Column(name = "actual_minor", nullable = false)
    private long actualMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 16)
    private String outcome;

    @Column(length = 255)
    private String note;

    @Column(name = "reconciled_by", nullable = false)
    private UUID reconciledBy;

    @Column(name = "reconciled_at", nullable = false)
    private Instant reconciledAt;

    protected CodReconciliationEntity() {
    }

    public CodReconciliationEntity(
            UUID id,
            UUID paymentId,
            long expectedMinor,
            long actualMinor,
            String currency,
            String outcome,
            String note,
            UUID reconciledBy,
            Instant reconciledAt
    ) {
        this.id = id;
        this.paymentId = paymentId;
        this.expectedMinor = expectedMinor;
        this.actualMinor = actualMinor;
        this.currency = currency;
        this.outcome = outcome;
        this.note = note;
        this.reconciledBy = reconciledBy;
        this.reconciledAt = reconciledAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public long getExpectedMinor() {
        return expectedMinor;
    }

    public long getActualMinor() {
        return actualMinor;
    }

    public String getCurrency() {
        return currency;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getNote() {
        return note;
    }

    public UUID getReconciledBy() {
        return reconciledBy;
    }

    public Instant getReconciledAt() {
        return reconciledAt;
    }
}
