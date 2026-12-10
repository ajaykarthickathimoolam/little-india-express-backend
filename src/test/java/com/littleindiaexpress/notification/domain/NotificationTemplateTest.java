package com.littleindiaexpress.notification.domain;

import com.littleindiaexpress.notification.domain.model.Notification;
import com.littleindiaexpress.notification.domain.model.NotificationStatus;
import com.littleindiaexpress.notification.domain.model.NotificationTemplate;
import com.littleindiaexpress.notification.domain.policy.TemplateRenderer;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationTemplateTest {

    private static final Instant NOW = Instant.parse("2026-12-09T15:00:00Z");

    @Test
    void rendersPlaceholders() {
        NotificationTemplate template = new NotificationTemplate(
                UUID.randomUUID(),
                "ORDER_PLACED",
                "OrderPlaced",
                "EMAIL",
                "We received order {{orderNumber}}",
                "Hi {{recipientName}}, total {{totalFormatted}}{{driverClause}}.",
                true
        );
        Map<String, String> variables = TemplateRenderer.variables("Asha", "LIE-100010", 2599L, "USD", "Ravi");
        assertThat(TemplateRenderer.subject(template, variables)).isEqualTo("We received order LIE-100010");
        assertThat(TemplateRenderer.body(template, variables))
                .isEqualTo("Hi Asha, total $25.99 with Ravi.");
    }

    @Test
    void draftBecomesSentAfterSuccessfulChannel() {
        NotificationTemplate template = new NotificationTemplate(
                UUID.randomUUID(), "ORDER_PLACED", "OrderPlaced", "EMAIL", "s", "b", true);
        Notification notification = Notification.draft(
                UUID.randomUUID(),
                "OrderPlaced",
                template,
                "asha@example.com",
                "subject",
                "body",
                UUID.randomUUID(),
                "LIE-1",
                NOW
        );
        notification.markSent("stub:1", NOW);
        assertThat(notification.status()).isEqualTo(NotificationStatus.SENT);
        assertThat(notification.alreadySent()).isTrue();
        assertThat(notification.latestAttempt().outcome()).isEqualTo("SENT");
    }
}
