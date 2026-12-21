package com.littleindiaexpress.notification.infrastructure.channel;

import com.littleindiaexpress.notification.application.port.out.NotificationChannel;
import com.littleindiaexpress.notification.domain.model.Notification;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@Primary
@ConditionalOnProperty(name = "lie.mail.enabled", havingValue = "true")
public class SmtpNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(SmtpNotificationChannel.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String mailUsername;

    public SmtpNotificationChannel(
            JavaMailSender mailSender,
            @Value("${lie.mail.from:}") String fromAddress,
            @Value("${lie.mail.username:}") String mailUsername
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.mailUsername = mailUsername;
    }

    @Override
    public String send(Notification notification) {
        String from = resolveFromAddress();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(from);
            helper.setTo(notification.recipient());
            helper.setSubject(notification.subject());
            helper.setText(notification.body(), false);
            mailSender.send(message);
            return "smtp:" + notification.id();
        } catch (MailAuthenticationException exception) {
            log.error(
                    "SMTP auth failed for {} (from={}). Use a Gmail App Password, not your normal login password.",
                    notification.recipient(),
                    from
            );
            throw new IllegalStateException(
                    "Gmail SMTP authentication failed. Set MAIL_PASSWORD to a Google App Password "
                            + "(Google Account → Security → App passwords), and MAIL_FROM to the same Gmail address.",
                    exception
            );
        } catch (MessagingException | MailException exception) {
            throw new IllegalStateException(
                    "Could not send email to " + notification.recipient() + ": " + exception.getMessage(),
                    exception
            );
        }
    }

    private String resolveFromAddress() {
        if (StringUtils.hasText(fromAddress) && fromAddress.contains("@")
                && !fromAddress.trim().toLowerCase().endsWith(".local")) {
            return fromAddress.trim();
        }
        if (StringUtils.hasText(mailUsername) && mailUsername.contains("@")) {
            return mailUsername.trim();
        }
        return StringUtils.hasText(fromAddress) ? fromAddress.trim() : "noreply@littleindiaexpress.local";
    }
}
