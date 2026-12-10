package com.littleindiaexpress.notification.infrastructure.channel;

import com.littleindiaexpress.notification.application.port.out.NotificationChannel;
import com.littleindiaexpress.notification.domain.model.Notification;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
@Primary
@ConditionalOnProperty(name = "lie.mail.enabled", havingValue = "true")
public class SmtpNotificationChannel implements NotificationChannel {

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public SmtpNotificationChannel(
            JavaMailSender mailSender,
            @Value("${lie.mail.from:noreply@littleindiaexpress.local}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    @Override
    public String send(Notification notification) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(notification.recipient());
            helper.setSubject(notification.subject());
            helper.setText(notification.body(), false);
            mailSender.send(message);
            return "smtp:" + notification.id();
        } catch (MessagingException | MailException exception) {
            throw new IllegalStateException(
                    "Could not send email to " + notification.recipient() + ": " + exception.getMessage(),
                    exception
            );
        }
    }
}
