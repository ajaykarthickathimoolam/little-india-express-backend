package com.littleindiaexpress.delivery.application.dto;

/**
 * @param sms     NOT_SENT, PENDING, DELIVERED, FAILED or UNKNOWN
 * @param emailed whether the email provider accepted the latest code
 */
public record OtpStatusResponse(String sms, boolean emailed) {
}
