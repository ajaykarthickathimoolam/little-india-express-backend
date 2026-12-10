package com.littleindiaexpress.reporting.application.port.in;

import com.littleindiaexpress.shared.application.event.OutboxMessage;

public interface ProjectReportingEventUseCase {

    boolean supports(String eventType);

    void project(OutboxMessage message);
}
