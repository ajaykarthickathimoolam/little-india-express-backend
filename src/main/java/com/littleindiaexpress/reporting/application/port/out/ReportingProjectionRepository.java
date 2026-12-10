package com.littleindiaexpress.reporting.application.port.out;

import com.littleindiaexpress.reporting.application.dto.CodReportRow;
import com.littleindiaexpress.reporting.application.dto.DailySalesResponse;
import com.littleindiaexpress.reporting.application.dto.DashboardResponse;
import com.littleindiaexpress.shared.application.event.OutboxMessage;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ReportingProjectionRepository {

    boolean alreadyApplied(UUID eventId);

    void markApplied(UUID eventId, String eventType, Instant at);

    void upsertOrderPlaced(
            UUID orderId,
            String orderNumber,
            UUID customerId,
            long totalMinor,
            String currency,
            Instant placedAt
    );

    void markOrderConfirmed(UUID orderId, Instant at);

    void markOrderCancelled(UUID orderId, Instant at);

    void markOrderDelivered(UUID orderId, Instant at);

    void upsertPaymentCreated(
            UUID paymentId,
            UUID orderId,
            String orderNumber,
            String method,
            long amountDueMinor,
            String currency,
            Instant at
    );

    void markPaymentAuthorized(UUID paymentId, Instant at);

    void markCodCollected(UUID paymentId, long amountCollectedMinor, Instant at);

    void markCodReconciled(UUID paymentId, String outcome, Instant at);

    DashboardResponse dashboard(Instant startOfDay, Instant endOfDay);

    List<DailySalesResponse> salesByDay(Instant fromInclusive, int days);

    List<CodReportRow> openCod(int limit);

    List<OutboxMessage> findHistory(Set<String> eventTypes, int limit);
}
