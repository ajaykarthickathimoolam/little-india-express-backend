package com.littleindiaexpress.reporting.domain;

import com.littleindiaexpress.reporting.application.service.ReportingApplicationService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReportingSupportTest {

    @Test
    void coversOrderPaymentAndCodLifecycleEvents() {
        assertThat(ReportingApplicationService.SUPPORTED).contains(
                "OrderPlaced",
                "OrderConfirmed",
                "OrderCancelled",
                "DeliveryCompleted",
                "PaymentCreated",
                "PaymentAuthorized",
                "CodCollectionRecorded",
                "CodReconciled"
        );
    }
}
