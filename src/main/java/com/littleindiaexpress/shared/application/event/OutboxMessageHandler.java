package com.littleindiaexpress.shared.application.event;

public interface OutboxMessageHandler {

    boolean supports(String eventType);

    void handle(OutboxMessage message);
}
