package com.littleindiaexpress.audit.domain;

import com.littleindiaexpress.audit.application.service.AuditApplicationService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuditSupportTest {

    @Test
    void coversSensitiveCommerceAndStaffEvents() {
        assertThat(AuditApplicationService.SUPPORTED).contains(
                "PriceChanged",
                "CodReconciled",
                "CodCashHandedOver",
                "StaffRoleAssigned",
                "StaffRoleRevoked",
                "OrderCancelled"
        );
    }
}
