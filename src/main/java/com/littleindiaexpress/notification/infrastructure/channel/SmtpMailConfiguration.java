package com.littleindiaexpress.notification.infrastructure.channel;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.util.StringUtils;

import java.util.Properties;

@Configuration
@ConditionalOnExpression("${lie.mail.enabled:false} && '${lie.mail.provider:smtp}'.equals('smtp')")
public class SmtpMailConfiguration {

    @Bean
    JavaMailSender lieMailSender(
            @Value("${lie.mail.host}") String host,
            @Value("${lie.mail.port:587}") int port,
            @Value("${lie.mail.username:}") String username,
            @Value("${lie.mail.password:}") String password,
            @Value("${lie.mail.smtp-auth:true}") boolean smtpAuth,
            @Value("${lie.mail.starttls:true}") boolean startTls
    ) {
        if (!StringUtils.hasText(host)) {
            throw new IllegalStateException("lie.mail.enabled=true requires lie.mail.host (MAIL_HOST)");
        }
        if (smtpAuth && !StringUtils.hasText(username)) {
            throw new IllegalStateException("lie.mail.smtp-auth=true requires lie.mail.username (MAIL_USERNAME)");
        }
        if (smtpAuth && !StringUtils.hasText(password)) {
            throw new IllegalStateException("lie.mail.smtp-auth=true requires lie.mail.password (MAIL_PASSWORD)");
        }

        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host.trim());
        sender.setPort(port);
        if (StringUtils.hasText(username)) {
            sender.setUsername(username.trim());
        }
        if (StringUtils.hasText(password)) {
            sender.setPassword(password);
        }

        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", String.valueOf(smtpAuth));
        props.put("mail.smtp.starttls.enable", String.valueOf(startTls));
        if (startTls) {
            props.put("mail.smtp.starttls.required", "true");
        }
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");
        return sender;
    }
}
