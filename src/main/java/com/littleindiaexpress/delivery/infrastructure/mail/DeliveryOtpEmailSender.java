package com.littleindiaexpress.delivery.infrastructure.mail;

import com.littleindiaexpress.delivery.application.port.out.DeliveryOtpSender;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
public class DeliveryOtpEmailSender implements DeliveryOtpSender {

    private static final Logger log = LoggerFactory.getLogger(DeliveryOtpEmailSender.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String fromAddress;
    private final boolean mailEnabled;

    public DeliveryOtpEmailSender(
            ObjectProvider<JavaMailSender> mailSender,
            @Value("${lie.mail.from:noreply@littleindiaexpress.local}") String fromAddress,
            @Value("${lie.mail.enabled:false}") boolean mailEnabled
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.mailEnabled = mailEnabled;
    }

    @Override
    public boolean send(String recipientEmail, String recipientName, String orderNumber, String otpCode) {
        String subject = "Delivery code for order " + orderNumber;
        String body = "Hi " + recipientName + ",\n\n"
                + "Your Little India Express delivery code for order " + orderNumber + " is " + otpCode + ".\n"
                + "Share this code with the delivery person to confirm handover.\n\n"
                + "This code expires in 15 minutes.\n";

        if (!mailEnabled) {
            log.warn(
                    "COD delivery OTP not emailed (MAIL_ENABLED=false). to={} order={} code={}",
                    recipientEmail,
                    orderNumber,
                    otpCode
            );
            return false;
        }

        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            throw new IllegalStateException(
                    "MAIL_ENABLED=true but JavaMailSender is not configured; set MAIL_HOST and credentials"
            );
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(recipientEmail);
            helper.setSubject(subject);
            helper.setText(body, false);
            sender.send(message);
            log.info("COD delivery OTP emailed to={} order={}", recipientEmail, orderNumber);
            return true;
        } catch (MessagingException | MailException exception) {
            throw new IllegalStateException(
                    "Could not send delivery OTP to " + recipientEmail + ": " + exception.getMessage(),
                    exception
            );
        }
    }
}
