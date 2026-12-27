package com.littleindiaexpress.shared.application.messaging;

public interface SmsSender {

    /**
     * @return delivered=true when a provider accepted the message, which does not prove the phone received it.
     *         Use {@link #status(String)} for that. Log-only mode returns delivered=false.
     */
    SendResult send(String phone, String body);

    /** Looks up what happened to an accepted message. */
    default Status status(String messageId) {
        return Status.UNKNOWN;
    }

    enum Status {
        /** Accepted, but the carrier has not confirmed it. Some carriers never do. */
        PENDING,
        DELIVERED,
        FAILED,
        UNKNOWN
    }

    record SendResult(boolean delivered, String detail, String messageId) {
        public SendResult(boolean delivered, String detail) {
            this(delivered, detail, null);
        }
    }
}
