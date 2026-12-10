package com.littleindiaexpress.audit.infrastructure.messaging;

import com.littleindiaexpress.audit.application.service.AuditApplicationService;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import com.littleindiaexpress.shared.application.event.OutboxMessageHandler;
import org.springframework.stereotype.Component;

@Component
public class AuditOutboxHandler implements OutboxMessageHandler {

    private final AuditApplicationService audit;

    public AuditOutboxHandler(AuditApplicationService audit) {
        this.audit = audit;
    }

    @Override
    public boolean supports(String eventType) {
        return audit.supports(eventType);
    }

    @Override
    public void handle(OutboxMessage message) {
        audit.project(message);
    }
}
