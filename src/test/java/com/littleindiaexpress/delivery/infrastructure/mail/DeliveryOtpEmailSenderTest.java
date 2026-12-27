package com.littleindiaexpress.delivery.infrastructure.mail;

import com.littleindiaexpress.delivery.application.port.out.DeliveryOtpSender;
import com.littleindiaexpress.shared.application.messaging.EmailSender;
import com.littleindiaexpress.shared.application.messaging.SmsSender;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DeliveryOtpEmailSenderTest {

    @Test
    void logOnlyChannelsDoNotCountAsDelivered() {
        DeliveryOtpEmailSender sender = new DeliveryOtpEmailSender(
                (phone, body) -> new SmsSender.SendResult(false, "log-only sms"),
                (to, subject, body) -> new EmailSender.SendResult(false, "log-only email")
        );

        DeliveryOtpSender.OtpDeliveryResult result = sender.deliver(
                "+15550100",
                "buyer@example.com",
                "Buyer",
                "LIE-1",
                "123456"
        );

        assertThat(result.smsSent()).isFalse();
        assertThat(result.emailed()).isFalse();
    }

    @Test
    void providerFailuresDoNotAbortHandover() {
        DeliveryOtpEmailSender sender = new DeliveryOtpEmailSender(
                (phone, body) -> {
                    throw new IllegalStateException("twilio down");
                },
                (to, subject, body) -> new EmailSender.SendResult(true, "resend:buyer@example.com")
        );

        DeliveryOtpSender.OtpDeliveryResult result = sender.deliver(
                "+15550100",
                "buyer@example.com",
                "Buyer",
                "LIE-1",
                "123456"
        );

        assertThat(result.smsSent()).isFalse();
        assertThat(result.emailed()).isTrue();
    }
}
