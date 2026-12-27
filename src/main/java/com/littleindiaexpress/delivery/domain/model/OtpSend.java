package com.littleindiaexpress.delivery.domain.model;

/**
 * How the current handover OTP reached the customer.
 *
 * @param count        codes sent for this delivery so far, across resends
 * @param smsMessageId provider id of the latest SMS, null when no SMS was accepted
 * @param emailed      whether the latest code was accepted for email
 */
public record OtpSend(int count, String smsMessageId, boolean emailed) {

    public static final OtpSend NONE = new OtpSend(0, null, false);

    public boolean smsSent() {
        return smsMessageId != null;
    }
}
