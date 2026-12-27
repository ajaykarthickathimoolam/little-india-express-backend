package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.messaging.SmsSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lie.sms.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingSmsSender.class);

    @Override
    public SendResult send(String phone, String body) {
        // The body can hold a delivery OTP, so it never goes to the log.
        log.info("SMS (log-only) to={} length={}", phone, body.length());
        return new SendResult(false, "log-only sms");
    }
}
