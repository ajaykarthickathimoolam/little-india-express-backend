package com.littleindiaexpress.delivery.infrastructure.mail;

import com.littleindiaexpress.delivery.application.port.out.DeliveryOtpSender;
import com.littleindiaexpress.shared.application.messaging.EmailSender;
import com.littleindiaexpress.shared.application.messaging.SmsSender;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class DeliveryOtpEmailSenderTest {

    @Test
    void logOnlyChannelsDoNotCountAsDelivered() {
        DeliveryOtpEmailSender sender = new DeliveryOtpEmailSender(
                (phone, body) -> new SmsSender.SendResult(false, "log-only sms"),
                (to, subject, body) -> new EmailSender.SendResult(false, "log-only email"),
                "https://shop.example"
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
                (to, subject, body) -> new EmailSender.SendResult(true, "resend:buyer@example.com"),
                "https://shop.example"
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

    @Test
    void designedEmailShowsTheCode() {
        AtomicReference<String> html = new AtomicReference<>();
        EmailSender email = new EmailSender() {
            @Override
            public SendResult send(String to, String subject, String body) {
                return new SendResult(true, "plain");
            }

            @Override
            public SendResult send(String to, String subject, String text, String page) {
                assertThat(text).contains("123456");
                html.set(page);
                return new SendResult(true, "html");
            }
        };

        new DeliveryOtpEmailSender((phone, body) -> new SmsSender.SendResult(false, "off"), email, "https://shop.example")
                .deliver(null, "buyer@example.com", "<b>Buyer</b>", "LIE-1", "123456");

        assertThat(html.get()).contains(">123456<", "&lt;b&gt;Buyer", "Expires in 15 minutes").doesNotContain("{{");
    }
}
