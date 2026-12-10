package com.littleindiaexpress.delivery.infrastructure.persistence.entity;

import com.littleindiaexpress.delivery.domain.model.DeliveryStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "delivery", name = "delivery_attempts")
public class DeliveryAttemptEntity {

    @Id
    private UUID id;

    @Column(name = "delivery_id", nullable = false)
    private UUID deliveryId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private DeliveryStatus outcome;

    @Column(length = 255)
    private String note;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    protected DeliveryAttemptEntity() {
    }

    public DeliveryAttemptEntity(UUID id, UUID deliveryId, DeliveryStatus outcome, String note, Instant attemptedAt) {
        this.id = id;
        this.deliveryId = deliveryId;
        this.outcome = outcome;
        this.note = note;
        this.attemptedAt = attemptedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDeliveryId() {
        return deliveryId;
    }

    public DeliveryStatus getOutcome() {
        return outcome;
    }

    public String getNote() {
        return note;
    }

    public Instant getAttemptedAt() {
        return attemptedAt;
    }
}
