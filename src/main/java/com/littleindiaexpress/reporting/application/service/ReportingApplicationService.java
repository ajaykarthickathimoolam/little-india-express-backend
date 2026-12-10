package com.littleindiaexpress.reporting.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.reporting.application.dto.CodReportRow;
import com.littleindiaexpress.reporting.application.dto.DailySalesResponse;
import com.littleindiaexpress.reporting.application.dto.DashboardResponse;
import com.littleindiaexpress.reporting.application.port.in.GetDashboardUseCase;
import com.littleindiaexpress.reporting.application.port.in.GetReportsUseCase;
import com.littleindiaexpress.reporting.application.port.in.ProjectReportingEventUseCase;
import com.littleindiaexpress.reporting.application.port.out.ReportingProjectionRepository;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ReportingApplicationService
        implements ProjectReportingEventUseCase, GetDashboardUseCase, GetReportsUseCase {

    public static final Set<String> SUPPORTED = Set.of(
            "OrderPlaced",
            "OrderConfirmed",
            "OrderCancelled",
            "DeliveryCompleted",
            "PaymentCreated",
            "PaymentAuthorized",
            "CodCollectionRecorded",
            "CodReconciled"
    );

    private final ReportingProjectionRepository projections;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public ReportingApplicationService(
            ReportingProjectionRepository projections,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.projections = projections;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    public boolean supports(String eventType) {
        return SUPPORTED.contains(eventType);
    }

    @Override
    @Transactional
    public void project(OutboxMessage message) {
        if (!supports(message.eventType()) || projections.alreadyApplied(message.id())) {
            return;
        }
        JsonNode payload = read(message.payload());
        Instant at = message.occurredAt() == null ? clock.instant() : message.occurredAt();
        switch (message.eventType()) {
            case "OrderPlaced" -> projections.upsertOrderPlaced(
                    uuid(payload, "orderId"),
                    text(payload, "orderNumber"),
                    uuid(payload, "customerId"),
                    payload.path("totalMinor").asLong(0),
                    textOr(payload, "currency", "USD"),
                    at
            );
            case "OrderConfirmed" -> projections.markOrderConfirmed(uuid(payload, "orderId"), at);
            case "OrderCancelled" -> projections.markOrderCancelled(uuid(payload, "orderId"), at);
            case "DeliveryCompleted" -> projections.markOrderDelivered(uuid(payload, "orderId"), at);
            case "PaymentCreated" -> projections.upsertPaymentCreated(
                    uuid(payload, "paymentId"),
                    uuid(payload, "orderId"),
                    text(payload, "orderNumber"),
                    text(payload, "method"),
                    payload.path("amountDueMinor").asLong(0),
                    textOr(payload, "currency", "USD"),
                    at
            );
            case "PaymentAuthorized" -> projections.markPaymentAuthorized(uuid(payload, "paymentId"), at);
            case "CodCollectionRecorded" -> projections.markCodCollected(
                    uuid(payload, "paymentId"),
                    payload.path("amountMinor").asLong(0),
                    at
            );
            case "CodReconciled" -> projections.markCodReconciled(
                    uuid(payload, "paymentId"),
                    text(payload, "outcome"),
                    at
            );
            default -> {
                return;
            }
        }
        projections.markApplied(message.id(), message.eventType(), clock.instant());
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        LocalDate today = LocalDate.now(clock);
        Instant start = today.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant end = today.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        return projections.dashboard(start, end);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DailySalesResponse> salesByDay(int days) {
        int window = Math.clamp(days, 1, 90);
        Instant from = LocalDate.now(clock).minusDays(window - 1L).atStartOfDay().toInstant(ZoneOffset.UTC);
        return projections.salesByDay(from, window);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CodReportRow> codOpenItems(int limit) {
        return projections.openCod(Math.clamp(limit, 1, 200));
    }

    @Transactional
    public int backfill(int limit) {
        int applied = 0;
        for (OutboxMessage message : projections.findHistory(SUPPORTED, limit)) {
            if (!projections.alreadyApplied(message.id())) {
                project(message);
                applied++;
            }
        }
        return applied;
    }

    private JsonNode read(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid reporting outbox payload", exception);
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static String textOr(JsonNode node, String field, String fallback) {
        String value = text(node, field);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static UUID uuid(JsonNode node, String field) {
        String value = text(node, field);
        return value == null || value.isBlank() ? null : UUID.fromString(value);
    }
}
