package com.littleindiaexpress.notification.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(schema = "notification", name = "notification_attempts")
public class NotificationAttemptEntity {

    @Id
    private UUID id;

    @Column(name = "notification_id", nullable = false)
    private UUID notificationId;

    @Column(nullable = false, length = 16)
    private String outcome;

    @Column(length = 512)
    private String detail;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    protected NotificationAttemptEntity() {
    }

    public NotificationAttemptEntity(
            UUID id,
            UUID notificationId,
            String outcome,
            String detail,
            Instant attemptedAt
    ) {
        this.id = id;
        this.notificationId = notificationId;
        this.outcome = outcome;
        this.detail = detail;
        this.attemptedAt = attemptedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getNotificationId() {
        return notificationId;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getDetail() {
        return detail;
    }

    public Instant getAttemptedAt() {
        return attemptedAt;
    }
}
