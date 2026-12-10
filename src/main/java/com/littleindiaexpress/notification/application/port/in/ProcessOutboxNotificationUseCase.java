package com.littleindiaexpress.notification.application.port.in;

import com.littleindiaexpress.shared.application.event.OutboxMessage;

public interface ProcessOutboxNotificationUseCase {

    void process(OutboxMessage message);
}
