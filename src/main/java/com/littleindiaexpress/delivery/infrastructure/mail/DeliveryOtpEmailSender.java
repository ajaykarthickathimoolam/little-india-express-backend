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
import org.springframework.util.StringUtils;

@Component
public class DeliveryOtpEmailSender implements DeliveryOtpSender {

    private static final Logger log = LoggerFactory.getLogger(DeliveryOtpEmailSender.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String fromAddress;
    private final String mailUsername;
    private final boolean mailEnabled;
    private final boolean smsEnabled;

    public DeliveryOtpEmailSender(
            ObjectProvider<JavaMailSender> mailSender,
            @Value("${lie.mail.from:noreply@littleindiaexpress.local}") String fromAddress,
            @Value("${lie.mail.username:}") String mailUsername,
            @Value("${lie.mail.enabled:false}") boolean mailEnabled,
            @Value("${lie.sms.enabled:false}") boolean smsEnabled
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.mailUsername = mailUsername;
        this.mailEnabled = mailEnabled;
        this.smsEnabled = smsEnabled;
    }

    @Override
    public OtpDeliveryResult deliver(
            String phone,
            String email,
            String recipientName,
            String orderNumber,
            String otpCode
    ) {
        boolean smsSent = sendSms(phone, recipientName, orderNumber, otpCode);
        boolean emailed = sendEmail(email, recipientName, orderNumber, otpCode);
        return new OtpDeliveryResult(smsSent, emailed);
    }

    private boolean sendSms(String phone, String recipientName, String orderNumber, String otpCode) {
        if (phone == null || phone.isBlank()) {
            return false;
        }
        String body = "Little India Express: your delivery code for order " + orderNumber + " is " + otpCode
                + ". Share it with the driver to confirm handover. Expires in 15 minutes.";
        if (!smsEnabled) {
            log.warn(
                    "Delivery OTP not SMS'd (SMS_ENABLED=false). to={} order={} code={}",
                    phone.trim(),
                    orderNumber,
                    otpCode
            );
            return false;
        }
        log.warn(
                "SMS_ENABLED=true but no SMS provider is configured yet. to={} order={} message={}",
                phone.trim(),
                orderNumber,
                body
        );
        return false;
    }

    private boolean sendEmail(String recipientEmail, String recipientName, String orderNumber, String otpCode) {
        if (recipientEmail == null || recipientEmail.isBlank()) {
            return false;
        }
        String subject = "Delivery code for order " + orderNumber;
        String body = "Hi " + recipientName + ",\n\n"
                + "Your Little India Express delivery code for order " + orderNumber + " is " + otpCode + ".\n"
                + "Share this code with the delivery person to confirm handover.\n\n"
                + "This code expires in 15 minutes.\n";

        if (!mailEnabled) {
            log.warn(
                    "Delivery OTP not emailed (MAIL_ENABLED=false). to={} order={} code={}",
                    recipientEmail,
                    orderNumber,
                    otpCode
            );
            return false;
        }

        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.error(
                    "MAIL_ENABLED=true but JavaMailSender is missing; OTP not emailed. to={} order={} code={}",
                    recipientEmail,
                    orderNumber,
                    otpCode
            );
            return false;
        }

        String from = resolveFromAddress();
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(from);
            helper.setTo(recipientEmail);
            helper.setSubject(subject);
            helper.setText(body, false);
            sender.send(message);
            log.info("Delivery OTP emailed to={} order={} from={}", recipientEmail, orderNumber, from);
            return true;
        } catch (MessagingException | MailException | IllegalArgumentException exception) {
            // Do not fail dispatch/complete — surface the code in admin when SMTP rejects.
            log.error(
                    "Could not email delivery OTP to={} order={} from={}: {} — code={}",
                    recipientEmail,
                    orderNumber,
                    from,
                    exception.getMessage(),
                    otpCode
            );
            return false;
        }
    }

    private String resolveFromAddress() {
        if (StringUtils.hasText(fromAddress)
                && !fromAddress.trim().toLowerCase().endsWith(".local")
                && fromAddress.contains("@")) {
            return fromAddress.trim();
        }
        if (StringUtils.hasText(mailUsername) && mailUsername.contains("@")) {
            return mailUsername.trim();
        }
        return StringUtils.hasText(fromAddress) ? fromAddress.trim() : "noreply@littleindiaexpress.local";
    }
}
