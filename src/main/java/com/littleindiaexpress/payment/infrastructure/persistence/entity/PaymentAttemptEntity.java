package com.littleindiaexpress.payment.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "payment", name = "payment_attempts")
public class PaymentAttemptEntity {

    @Id
    private UUID id;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(nullable = false, length = 32)
    private String provider;

    @Column(nullable = false, length = 16)
    private String outcome;

    @Column(name = "provider_ref", length = 64)
    private String providerRef;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    protected PaymentAttemptEntity() {
    }

    public PaymentAttemptEntity(
            UUID id,
            UUID paymentId,
            String provider,
            String outcome,
            String providerRef,
            Instant attemptedAt
    ) {
        this.id = id;
        this.paymentId = paymentId;
        this.provider = provider;
        this.outcome = outcome;
        this.providerRef = providerRef;
        this.attemptedAt = attemptedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public String getProvider() {
        return provider;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getProviderRef() {
        return providerRef;
    }

    public Instant getAttemptedAt() {
        return attemptedAt;
    }
}
