package com.littleindiaexpress.delivery.infrastructure.mail;

import com.littleindiaexpress.delivery.application.port.out.DeliveryOtpSender;
import com.littleindiaexpress.shared.application.messaging.EmailLayout;
import com.littleindiaexpress.shared.application.messaging.EmailSender;
import com.littleindiaexpress.shared.application.messaging.SmsSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DeliveryOtpEmailSender implements DeliveryOtpSender {

    private static final Logger log = LoggerFactory.getLogger(DeliveryOtpEmailSender.class);

    private final SmsSender smsSender;
    private final EmailSender emailSender;
    private final String storeUrl;

    public DeliveryOtpEmailSender(
            SmsSender smsSender,
            EmailSender emailSender,
            @Value("${lie.store-url}") String storeUrl
    ) {
        this.smsSender = smsSender;
        this.emailSender = emailSender;
        this.storeUrl = storeUrl;
    }

    @Override
    public OtpDeliveryResult deliver(
            String phone,
            String email,
            String recipientName,
            String orderNumber,
            String otpCode
    ) {
        String smsMessageId = sendSms(phone, orderNumber, otpCode);
        boolean emailed = sendEmail(email, recipientName, orderNumber, otpCode);
        return new OtpDeliveryResult(smsMessageId, emailed);
    }

    @Override
    public SmsSender.Status smsStatus(String smsMessageId) {
        return smsSender.status(smsMessageId);
    }

    private String sendSms(String phone, String orderNumber, String otpCode) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String body = "Little India Express: your delivery code for order " + orderNumber + " is " + otpCode
                + ". Share it with the driver to confirm handover. Expires in 15 minutes.";
        try {
            SmsSender.SendResult result = smsSender.send(phone, body);
            if (!result.delivered()) {
                log.warn("Delivery OTP SMS not delivered. to={} order={} detail={}", phone.trim(), orderNumber, result.detail());
                return null;
            }
            return result.messageId();
        } catch (RuntimeException exception) {
            log.error("Could not SMS delivery OTP to={} order={}: {}", phone.trim(), orderNumber, exception.getMessage());
            return null;
        }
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
        try {
            EmailSender.SendResult result = emailSender.send(
                    recipientEmail, subject, body, html(recipientName, orderNumber, otpCode));
            if (!result.delivered()) {
                log.warn("Delivery OTP email not delivered. to={} order={} detail={}", recipientEmail, orderNumber, result.detail());
            }
            return result.delivered();
        } catch (RuntimeException exception) {
            log.error("Could not email delivery OTP to={} order={}: {}", recipientEmail, orderNumber, exception.getMessage());
            return false;
        }
    }

    private String html(String recipientName, String orderNumber, String otpCode) {
        // Letter spacing, not real spaces, so the code still copies as one number.
        String card = """
                <p style="margin:0;font-family:Arial,Helvetica,sans-serif;font-size:14px;line-height:20px;color:#5C6470;text-align:center;">Your code</p>
                <p style="margin:6px 0 8px;font-family:Arial,Helvetica,sans-serif;font-size:42px;font-weight:bold;line-height:50px;letter-spacing:8px;color:#0B1F4A;text-align:center;">%s</p>
                <p style="margin:0;font-family:Arial,Helvetica,sans-serif;font-size:14px;line-height:20px;color:#5C6470;text-align:center;">Expires in 15 minutes</p>
                """.formatted(EmailLayout.escape(otpCode));
        return EmailLayout.render(
                storeUrl,
                EmailLayout.Tone.GOOD,
                "Delivery code",
                "Your delivery code",
                "Hi " + recipientName + ", this code is for order " + orderNumber
                        + ". Share it only with your driver at the door.",
                card,
                null
        );
    }
}
