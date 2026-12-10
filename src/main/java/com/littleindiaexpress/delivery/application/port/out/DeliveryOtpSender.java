package com.littleindiaexpress.delivery.application.port.out;

public interface DeliveryOtpSender {

    /**
     * @return true when the OTP was emailed to the customer; false when only logged (mail disabled)
     */
    boolean send(String recipientEmail, String recipientName, String orderNumber, String otpCode);
}
