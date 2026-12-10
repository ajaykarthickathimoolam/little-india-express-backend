package com.littleindiaexpress.notification.domain.model;

import java.time.Instant;
import java.util.UUID;

public final class Notification {

    private final UUID id;
    private final UUID sourceEventId;
    private final String eventType;
    private final String templateCode;
    private final String channel;
    private final String recipient;
    private final String subject;
    private final String body;
    private final UUID orderId;
    private final String orderNumber;
    private final Instant createdAt;
    private NotificationStatus status;
    private Instant updatedAt;
    private NotificationAttempt latestAttempt;

    private Notification(
            UUID id,
            UUID sourceEventId,
            String eventType,
            String templateCode,
            String channel,
            String recipient,
            String subject,
            String body,
            NotificationStatus status,
            UUID orderId,
            String orderNumber,
            Instant createdAt,
            Instant updatedAt,
            NotificationAttempt latestAttempt
    ) {
        this.id = id;
        this.sourceEventId = sourceEventId;
        this.eventType = eventType;
        this.templateCode = templateCode;
        this.channel = channel;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.status = status;
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.latestAttempt = latestAttempt;
    }

    public static Notification draft(
            UUID sourceEventId,
            String eventType,
            NotificationTemplate template,
            String recipient,
            String subject,
            String body,
            UUID orderId,
            String orderNumber,
            Instant now
    ) {
        return new Notification(
                UUID.randomUUID(),
                sourceEventId,
                eventType,
                template.code(),
                template.channel(),
                recipient,
                subject,
                body,
                NotificationStatus.PENDING,
                orderId,
                orderNumber,
                now,
                now,
                null
        );
    }

    public static Notification restore(
            UUID id,
            UUID sourceEventId,
            String eventType,
            String templateCode,
            String channel,
            String recipient,
            String subject,
            String body,
            NotificationStatus status,
            UUID orderId,
            String orderNumber,
            Instant createdAt,
            Instant updatedAt,
            NotificationAttempt latestAttempt
    ) {
        return new Notification(
                id, sourceEventId, eventType, templateCode, channel, recipient, subject, body,
                status, orderId, orderNumber, createdAt, updatedAt, latestAttempt
        );
    }

    public NotificationAttempt markSent(String detail, Instant now) {
        latestAttempt = NotificationAttempt.sent(detail, now);
        status = NotificationStatus.SENT;
        updatedAt = now;
        return latestAttempt;
    }

    public NotificationAttempt markFailed(String detail, Instant now) {
        latestAttempt = NotificationAttempt.failed(detail, now);
        status = NotificationStatus.FAILED;
        updatedAt = now;
        return latestAttempt;
    }

    public boolean alreadySent() {
        return status == NotificationStatus.SENT;
    }

    public UUID id() {
        return id;
    }

    public UUID sourceEventId() {
        return sourceEventId;
    }

    public String eventType() {
        return eventType;
    }

    public String templateCode() {
        return templateCode;
    }

    public String channel() {
        return channel;
    }

    public String recipient() {
        return recipient;
    }

    public String subject() {
        return subject;
    }

    public String body() {
        return body;
    }

    public NotificationStatus status() {
        return status;
    }

    public UUID orderId() {
        return orderId;
    }

    public String orderNumber() {
        return orderNumber;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public NotificationAttempt latestAttempt() {
        return latestAttempt;
    }
}
