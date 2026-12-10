package com.littleindiaexpress.audit.application.port.in;

import com.littleindiaexpress.shared.application.event.OutboxMessage;

public interface ProjectAuditEventUseCase {

    boolean supports(String eventType);

    void project(OutboxMessage message);
}
