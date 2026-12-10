package com.littleindiaexpress.audit.infrastructure.messaging;

import com.littleindiaexpress.audit.application.service.AuditApplicationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class AuditBackfillJob {

    private static final Logger log = LoggerFactory.getLogger(AuditBackfillJob.class);

    private final AuditApplicationService audit;

    public AuditBackfillJob(AuditApplicationService audit) {
        this.audit = audit;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void backfillOnStartup() {
        int applied = audit.backfill(3000);
        if (applied > 0) {
            log.info("Audit backfill applied {} outbox events", applied);
        }
    }
}
