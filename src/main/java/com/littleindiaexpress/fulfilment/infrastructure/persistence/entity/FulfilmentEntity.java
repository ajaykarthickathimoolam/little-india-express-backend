package com.littleindiaexpress.fulfilment.infrastructure.persistence.entity;

import com.littleindiaexpress.fulfilment.domain.model.FulfilmentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "fulfilment", name = "fulfilments")
public class FulfilmentEntity {

    @Id
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true)
    private UUID orderId;

    @Column(name = "order_number", nullable = false, length = 20)
    private String orderNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private FulfilmentStatus status;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "ready_at")
    private Instant readyAt;

    protected FulfilmentEntity() {
    }

    public FulfilmentEntity(
            UUID id,
            UUID orderId,
            String orderNumber,
            FulfilmentStatus status,
            Long version,
            Instant startedAt,
            Instant updatedAt,
            Instant readyAt
    ) {
        this.id = id;
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.status = status;
        this.version = version;
        this.startedAt = startedAt;
        this.updatedAt = updatedAt;
        this.readyAt = readyAt;
    }

    public void apply(FulfilmentStatus status, Instant updatedAt, Instant readyAt) {
        this.status = status;
        this.updatedAt = updatedAt;
        this.readyAt = readyAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public FulfilmentStatus getStatus() {
        return status;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getReadyAt() {
        return readyAt;
    }
}
