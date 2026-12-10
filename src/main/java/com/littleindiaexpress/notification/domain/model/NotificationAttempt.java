package com.littleindiaexpress.notification.domain.model;

import java.time.Instant;
import java.util.UUID;

public record NotificationAttempt(
        UUID id,
        String outcome,
        String detail,
        Instant attemptedAt
) {

    public static NotificationAttempt sent(String detail, Instant at) {
        return new NotificationAttempt(UUID.randomUUID(), "SENT", detail, at);
    }

    public static NotificationAttempt failed(String detail, Instant at) {
        return new NotificationAttempt(UUID.randomUUID(), "FAILED", detail, at);
    }
}
