package com.littleindiaexpress.notification.application.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID notificationId,
        UUID sourceEventId,
        String eventType,
        String templateCode,
        String channel,
        String recipient,
        String subject,
        String body,
        String status,
        String detail,
        UUID orderId,
        String orderNumber,
        Instant createdAt,
        Instant updatedAt
) {
}
