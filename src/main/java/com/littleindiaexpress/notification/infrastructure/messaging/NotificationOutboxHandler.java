package com.littleindiaexpress.notification.infrastructure.messaging;

import com.littleindiaexpress.notification.application.service.NotificationApplicationService;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import com.littleindiaexpress.shared.application.event.OutboxMessageHandler;
import org.springframework.stereotype.Component;

@Component
public class NotificationOutboxHandler implements OutboxMessageHandler {

    private final NotificationApplicationService notifications;

    public NotificationOutboxHandler(NotificationApplicationService notifications) {
        this.notifications = notifications;
    }

    @Override
    public boolean supports(String eventType) {
        return notifications.supports(eventType);
    }

    @Override
    public void handle(OutboxMessage message) {
        notifications.process(message);
    }
}
