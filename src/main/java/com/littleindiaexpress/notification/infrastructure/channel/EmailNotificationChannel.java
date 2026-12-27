package com.littleindiaexpress.notification.infrastructure.channel;

import com.littleindiaexpress.notification.application.port.out.NotificationChannel;
import com.littleindiaexpress.notification.domain.model.Notification;
import com.littleindiaexpress.shared.application.messaging.EmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EmailNotificationChannel implements NotificationChannel {

    private final EmailSender emailSender;
    private final OrderEmailComposer composer;
    private final boolean mailEnabled;

    public EmailNotificationChannel(
            EmailSender emailSender,
            OrderEmailComposer composer,
            @Value("${lie.mail.enabled:false}") boolean mailEnabled
    ) {
        this.emailSender = emailSender;
        this.composer = composer;
        this.mailEnabled = mailEnabled;
    }

    @Override
    public boolean supports(String channel) {
        return "EMAIL".equals(channel);
    }

    @Override
    public String send(Notification notification) {
        EmailSender.SendResult result = emailSender.send(
                notification.recipient(),
                notification.subject(),
                notification.body(),
                composer.compose(notification)
        );
        if (mailEnabled && !result.delivered()) {
            throw new IllegalStateException(result.detail());
        }
        return result.detail();
    }
}
