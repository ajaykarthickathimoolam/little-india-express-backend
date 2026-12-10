package com.littleindiaexpress.audit.application.port.in;

import com.littleindiaexpress.audit.application.dto.AuditEntryResponse;

import java.util.List;

public interface ListAuditEntriesUseCase {

    List<AuditEntryResponse> listRecent(String action, int limit);
}
