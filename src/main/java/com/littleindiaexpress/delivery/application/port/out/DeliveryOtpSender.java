package com.littleindiaexpress.delivery.application.port.out;

public interface DeliveryOtpSender {

    /**
     * Sends the handover OTP to the customer phone (preferred) and email when present.
     *
     * @return which channels actually delivered; both false means only logged (dev/local)
     */
    OtpDeliveryResult deliver(String phone, String email, String recipientName, String orderNumber, String otpCode);

    record OtpDeliveryResult(boolean smsSent, boolean emailed) {
        public boolean anyChannelDelivered() {
            return smsSent || emailed;
        }
    }
}
