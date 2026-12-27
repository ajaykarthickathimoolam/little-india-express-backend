package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.messaging.EmailLayout;
import com.littleindiaexpress.shared.application.messaging.EmailSender;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@ConditionalOnExpression("${lie.mail.enabled:false} && '${lie.mail.provider:smtp}'.equals('smtp')")
public class SmtpEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(SmtpEmailSender.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String mailUsername;

    public SmtpEmailSender(
            JavaMailSender mailSender,
            @Value("${lie.mail.from:}") String fromAddress,
            @Value("${lie.mail.username:}") String mailUsername
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.mailUsername = mailUsername;
    }

    @Override
    public SendResult send(String to, String subject, String body) {
        return send(to, subject, body, null);
    }

    @Override
    public SendResult send(String to, String subject, String text, String html) {
        String from = resolveFromAddress();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, html != null, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            if (html == null) {
                helper.setText(text, false);
            } else {
                helper.setText(text, html);
                helper.addInline(EmailLayout.LOGO_CONTENT_ID, new ClassPathResource(EmailLayout.LOGO_RESOURCE), "image/jpeg");
            }
            mailSender.send(message);
            return new SendResult(true, "smtp:" + to);
        } catch (MailAuthenticationException exception) {
            log.error("SMTP auth failed for {} (from={}). Use a Gmail App Password.", to, from);
            throw new IllegalStateException(
                    "SMTP authentication failed. Set MAIL_PASSWORD to the provider app password and MAIL_FROM to the sending address.",
                    exception
            );
        } catch (MessagingException | MailException | IllegalArgumentException exception) {
            throw new IllegalStateException("Could not send email to " + to + ": " + exception.getMessage(), exception);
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
        throw new IllegalStateException("MAIL_FROM or MAIL_USERNAME must be a real sending address");
    }
}
