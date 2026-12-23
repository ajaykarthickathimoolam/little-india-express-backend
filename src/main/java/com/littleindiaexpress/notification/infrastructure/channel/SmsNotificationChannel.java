package com.littleindiaexpress.notification.infrastructure.channel;

import com.littleindiaexpress.notification.application.port.out.NotificationChannel;
import com.littleindiaexpress.notification.domain.model.Notification;
import com.littleindiaexpress.shared.application.messaging.SmsSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SmsNotificationChannel implements NotificationChannel {

    private final SmsSender smsSender;
    private final boolean smsEnabled;

    public SmsNotificationChannel(
            SmsSender smsSender,
            @Value("${lie.sms.enabled:false}") boolean smsEnabled
    ) {
        this.smsSender = smsSender;
        this.smsEnabled = smsEnabled;
    }

    @Override
    public boolean supports(String channel) {
        return "SMS".equals(channel);
    }

    @Override
    public String send(Notification notification) {
        SmsSender.SendResult result = smsSender.send(notification.recipient(), notification.body());
        if (smsEnabled && !result.delivered()) {
            throw new IllegalStateException(result.detail());
        }
        return result.detail();
    }
}
