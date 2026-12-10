package com.littleindiaexpress.reporting.infrastructure.messaging;

import com.littleindiaexpress.reporting.application.service.ReportingApplicationService;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import com.littleindiaexpress.shared.application.event.OutboxMessageHandler;
import org.springframework.stereotype.Component;

@Component
public class ReportingOutboxHandler implements OutboxMessageHandler {

    private final ReportingApplicationService reporting;

    public ReportingOutboxHandler(ReportingApplicationService reporting) {
        this.reporting = reporting;
    }

    @Override
    public boolean supports(String eventType) {
        return reporting.supports(eventType);
    }

    @Override
    public void handle(OutboxMessage message) {
        reporting.project(message);
    }
}
