package com.littleindiaexpress.delivery.application.port.out;

import com.littleindiaexpress.shared.application.messaging.SmsSender;

public interface DeliveryOtpSender {

    /**
     * Sends the handover OTP to the customer phone (preferred) and email when present.
     *
     * @return which channels accepted the code; none means the customer has not been sent it
     */
    OtpDeliveryResult deliver(String phone, String email, String recipientName, String orderNumber, String otpCode);

    SmsSender.Status smsStatus(String smsMessageId);

    /** @param smsMessageId provider id of the accepted SMS, null when no SMS was accepted */
    record OtpDeliveryResult(String smsMessageId, boolean emailed) {
        public boolean smsSent() {
            return smsMessageId != null;
        }
    }
}
