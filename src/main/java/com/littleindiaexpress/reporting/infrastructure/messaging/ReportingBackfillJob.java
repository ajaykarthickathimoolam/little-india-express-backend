package com.littleindiaexpress.reporting.infrastructure.messaging;

import com.littleindiaexpress.reporting.application.service.ReportingApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ReportingBackfillJob {

    private static final Logger log = LoggerFactory.getLogger(ReportingBackfillJob.class);

    private final ReportingApplicationService reporting;

    public ReportingBackfillJob(ReportingApplicationService reporting) {
        this.reporting = reporting;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void backfillOnStartup() {
        int applied = reporting.backfill(2000);
        if (applied > 0) {
            log.info("Reporting backfill applied {} outbox events", applied);
        }
    }
}
