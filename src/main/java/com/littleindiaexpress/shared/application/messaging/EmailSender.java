package com.littleindiaexpress.shared.application.messaging;

public interface EmailSender {

    /**
     * @return delivered=true only when a provider accepted the message.
     *         Local log-only mode returns delivered=false so OTP codes stay visible to staff.
     */
    SendResult send(String to, String subject, String body);

    /**
     * Sends a designed email with a plain text version for apps that do not show HTML.
     *
     * @param html a page from {@link EmailLayout}; providers attach the logo it refers to
     */
    default SendResult send(String to, String subject, String text, String html) {
        return send(to, subject, text);
    }

    record SendResult(boolean delivered, String detail) {
    }
}
