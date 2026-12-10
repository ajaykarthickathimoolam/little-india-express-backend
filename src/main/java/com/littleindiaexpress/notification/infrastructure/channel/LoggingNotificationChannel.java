package com.littleindiaexpress.notification.infrastructure.channel;

import com.littleindiaexpress.notification.application.port.out.NotificationChannel;
import com.littleindiaexpress.notification.domain.model.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default channel when SMTP is off. Set {@code MAIL_ENABLED=true} and {@code MAIL_HOST} to send real email.
 */
@Component
@ConditionalOnProperty(name = "lie.mail.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationChannel.class);

    @Override
    public String send(Notification notification) {
        log.info(
                "EMAIL (log-only) to={} subject={} event={} order={}",
                notification.recipient(),
                notification.subject(),
                notification.eventType(),
                notification.orderNumber()
        );
        return "log:" + notification.id();
    }
}
