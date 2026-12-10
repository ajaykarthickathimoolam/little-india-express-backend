package com.littleindiaexpress.audit.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.audit.application.dto.AuditEntryResponse;
import com.littleindiaexpress.audit.application.port.in.ListAuditEntriesUseCase;
import com.littleindiaexpress.audit.application.port.in.ProjectAuditEventUseCase;
import com.littleindiaexpress.audit.application.port.out.AuditRepository;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AuditApplicationService implements ProjectAuditEventUseCase, ListAuditEntriesUseCase {

    public static final Set<String> SUPPORTED = Set.of(
            "PriceChanged",
            "ProductPublished",
            "StockReserved",
            "StockReleased",
            "StockConsumed",
            "OrderConfirmed",
            "OrderCancelled",
            "PaymentAuthorized",
            "CodCollectionRecorded",
            "CodCashHandedOver",
            "CodReconciled",
            "StaffRoleAssigned",
            "StaffRoleRevoked"
    );

    private final AuditRepository audits;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public AuditApplicationService(AuditRepository audits, ObjectMapper objectMapper, Clock clock) {
        this.audits = audits;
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
        if (!supports(message.eventType()) || audits.alreadyApplied(message.id())) {
            return;
        }
        JsonNode payload = read(message.payload());
        Instant occurredAt = message.occurredAt() == null ? clock.instant() : message.occurredAt();
        String action = actionFor(message.eventType());
        UUID actor = firstUuid(payload, "actorUserId", "staffUserId", "handedOverBy", "reconciledBy", "collectedBy");
        String summary = summaryFor(message.eventType(), payload, message.aggregateId());
        audits.insertEntry(
                UUID.randomUUID(),
                message.id(),
                message.eventType(),
                action,
                actor,
                message.aggregateType(),
                message.aggregateId(),
                summary,
                message.payload(),
                occurredAt,
                clock.instant()
        );
        audits.markApplied(message.id(), message.eventType(), clock.instant());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditEntryResponse> listRecent(String action, int limit) {
        return audits.findRecent(action, Math.clamp(limit, 1, 200));
    }

    @Transactional
    public int backfill(int limit) {
        int applied = 0;
        for (OutboxMessage message : audits.findHistory(SUPPORTED, limit)) {
            if (!audits.alreadyApplied(message.id())) {
                project(message);
                applied++;
            }
        }
        return applied;
    }

    private static String actionFor(String eventType) {
        return switch (eventType) {
            case "PriceChanged" -> "PRICE_CHANGE";
            case "ProductPublished" -> "PRODUCT_PUBLISH";
            case "StockReserved", "StockReleased", "StockConsumed" -> "STOCK_CHANGE";
            case "OrderConfirmed", "OrderCancelled" -> "ORDER_STATUS";
            case "PaymentAuthorized" -> "PAYMENT";
            case "CodCollectionRecorded", "CodCashHandedOver", "CodReconciled" -> "COD_CASH";
            case "StaffRoleAssigned", "StaffRoleRevoked" -> "STAFF_ROLE";
            default -> "OTHER";
        };
    }

    private static String summaryFor(String eventType, JsonNode payload, String aggregateId) {
        return switch (eventType) {
            case "PriceChanged" -> "Price set to "
                    + payload.path("newAmountMinor").asLong()
                    + " for variant "
                    + text(payload, "variantId");
            case "ProductPublished" -> "Product published " + firstText(payload, "productId", "name", aggregateId);
            case "StockReserved" -> "Stock reserved qty " + payload.path("quantity").asInt()
                    + " variant " + text(payload, "variantId");
            case "StockReleased" -> "Stock released (" + textOr(payload, "outcome", "RELEASED") + ") "
                    + textOr(payload, "reason", "");
            case "StockConsumed" -> "Stock sold qty " + payload.path("quantity").asInt()
                    + " variant " + text(payload, "variantId");
            case "OrderConfirmed" -> "Order confirmed " + textOr(payload, "orderNumber", aggregateId);
            case "OrderCancelled" -> "Order cancelled " + textOr(payload, "orderNumber", aggregateId);
            case "PaymentAuthorized" -> "Payment authorized "
                    + textOr(payload, "orderNumber", aggregateId);
            case "CodCollectionRecorded" -> "COD collected "
                    + payload.path("amountMinor").asLong()
                    + " for order "
                    + textOr(payload, "orderId", aggregateId);
            case "CodCashHandedOver" -> "COD cash handed to " + textOr(payload, "receivedBy", "finance");
            case "CodReconciled" -> "COD reconciled " + textOr(payload, "outcome", "")
                    + " expected " + payload.path("expectedMinor").asLong()
                    + " actual " + payload.path("actualMinor").asLong();
            case "StaffRoleAssigned" -> "Role " + text(payload, "roleName")
                    + " assigned to " + textOr(payload, "email", text(payload, "userId"));
            case "StaffRoleRevoked" -> "Role " + text(payload, "roleName")
                    + " revoked from " + textOr(payload, "email", text(payload, "userId"));
            default -> eventType + " on " + aggregateId;
        };
    }

    private JsonNode read(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid audit outbox payload", exception);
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

    private static String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = text(node, field);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static UUID firstUuid(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = text(node, field);
            if (value != null && !value.isBlank()) {
                try {
                    return UUID.fromString(value);
                } catch (IllegalArgumentException ignored) {
                    // try next
                }
            }
        }
        return null;
    }
}
