package com.littleindiaexpress.shared.application.messaging;

public interface EmailSender {

    /**
     * @return delivered=true only when a provider accepted the message.
     *         Local log-only mode returns delivered=false so OTP codes stay visible to staff.
     */
    SendResult send(String to, String subject, String body);

    record SendResult(boolean delivered, String detail) {
    }
}
