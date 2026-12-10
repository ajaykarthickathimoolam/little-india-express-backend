package com.littleindiaexpress.audit.api.controller;

import com.littleindiaexpress.audit.application.dto.AuditEntryResponse;
import com.littleindiaexpress.audit.application.port.in.ListAuditEntriesUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/audit")
public class AdminAuditController {

    private final ListAuditEntriesUseCase audits;

    public AdminAuditController(ListAuditEntriesUseCase audits) {
        this.audits = audits;
    }

    @GetMapping
    public List<AuditEntryResponse> list(
            @RequestParam(required = false) String action,
            @RequestParam(defaultValue = "50") int limit
    ) {
        return audits.listRecent(action, limit);
    }
}
