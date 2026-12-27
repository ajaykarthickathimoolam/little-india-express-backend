package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.messaging.EmailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lie.mail.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public SendResult send(String to, String subject, String body) {
        log.info("EMAIL (log-only) to={} subject={}", to, subject);
        return new SendResult(false, "log-only email");
    }
}
