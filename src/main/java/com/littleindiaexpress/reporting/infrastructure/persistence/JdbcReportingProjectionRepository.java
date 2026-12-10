package com.littleindiaexpress.reporting.infrastructure.persistence;

import com.littleindiaexpress.reporting.application.dto.CodReportRow;
import com.littleindiaexpress.reporting.application.dto.DailySalesResponse;
import com.littleindiaexpress.reporting.application.dto.DashboardResponse;
import com.littleindiaexpress.reporting.application.port.out.ReportingProjectionRepository;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class JdbcReportingProjectionRepository implements ReportingProjectionRepository {

    private final JdbcTemplate jdbc;

    public JdbcReportingProjectionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean alreadyApplied(UUID eventId) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM reporting.applied_events WHERE event_id = ?",
                Integer.class,
                eventId
        );
        return count != null && count > 0;
    }

    @Override
    public void markApplied(UUID eventId, String eventType, Instant at) {
        jdbc.update(
                """
                INSERT INTO reporting.applied_events (event_id, event_type, applied_at)
                VALUES (?, ?, ?)
                ON CONFLICT (event_id) DO NOTHING
                """,
                eventId,
                eventType,
                Timestamp.from(at)
        );
    }

    @Override
    public void upsertOrderPlaced(
            UUID orderId,
            String orderNumber,
            UUID customerId,
            long totalMinor,
            String currency,
            Instant placedAt
    ) {
        jdbc.update(
                """
                INSERT INTO reporting.order_facts
                    (order_id, order_number, customer_id, status, total_minor, currency, placed_at, updated_at)
                VALUES (?, ?, ?, 'PLACED', ?, ?, ?, ?)
                ON CONFLICT (order_id) DO UPDATE SET
                    order_number = EXCLUDED.order_number,
                    customer_id = EXCLUDED.customer_id,
                    total_minor = EXCLUDED.total_minor,
                    currency = EXCLUDED.currency,
                    placed_at = EXCLUDED.placed_at,
                    updated_at = EXCLUDED.updated_at
                """,
                orderId,
                orderNumber,
                customerId,
                totalMinor,
                currency,
                Timestamp.from(placedAt),
                Timestamp.from(placedAt)
        );
    }

    @Override
    public void markOrderConfirmed(UUID orderId, Instant at) {
        jdbc.update(
                """
                UPDATE reporting.order_facts
                SET status = 'CONFIRMED', confirmed_at = ?, updated_at = ?
                WHERE order_id = ? AND status <> 'CANCELLED'
                """,
                Timestamp.from(at),
                Timestamp.from(at),
                orderId
        );
    }

    @Override
    public void markOrderCancelled(UUID orderId, Instant at) {
        jdbc.update(
                """
                UPDATE reporting.order_facts
                SET status = 'CANCELLED', cancelled_at = ?, updated_at = ?
                WHERE order_id = ?
                """,
                Timestamp.from(at),
                Timestamp.from(at),
                orderId
        );
    }

    @Override
    public void markOrderDelivered(UUID orderId, Instant at) {
        jdbc.update(
                """
                UPDATE reporting.order_facts
                SET delivered_at = ?, updated_at = ?
                WHERE order_id = ? AND status <> 'CANCELLED'
                """,
                Timestamp.from(at),
                Timestamp.from(at),
                orderId
        );
    }

    @Override
    public void upsertPaymentCreated(
            UUID paymentId,
            UUID orderId,
            String orderNumber,
            String method,
            long amountDueMinor,
            String currency,
            Instant at
    ) {
        jdbc.update(
                """
                INSERT INTO reporting.payment_facts
                    (payment_id, order_id, order_number, method, status, amount_due_minor, currency, created_at, updated_at)
                VALUES (?, ?, ?, ?, 'PAYMENT_DUE', ?, ?, ?, ?)
                ON CONFLICT (payment_id) DO UPDATE SET
                    order_number = EXCLUDED.order_number,
                    method = EXCLUDED.method,
                    amount_due_minor = EXCLUDED.amount_due_minor,
                    currency = EXCLUDED.currency,
                    updated_at = EXCLUDED.updated_at
                """,
                paymentId,
                orderId,
                orderNumber,
                method,
                amountDueMinor,
                currency,
                Timestamp.from(at),
                Timestamp.from(at)
        );
    }

    @Override
    public void markPaymentAuthorized(UUID paymentId, Instant at) {
        jdbc.update(
                """
                UPDATE reporting.payment_facts
                SET status = 'AUTHORIZED', updated_at = ?
                WHERE payment_id = ?
                """,
                Timestamp.from(at),
                paymentId
        );
    }

    @Override
    public void markCodCollected(UUID paymentId, long amountCollectedMinor, Instant at) {
        jdbc.update(
                """
                UPDATE reporting.payment_facts
                SET status = 'COLLECTED_PENDING_RECONCILIATION',
                    amount_collected_minor = ?,
                    updated_at = ?
                WHERE payment_id = ?
                """,
                amountCollectedMinor,
                Timestamp.from(at),
                paymentId
        );
    }

    @Override
    public void markCodReconciled(UUID paymentId, String outcome, Instant at) {
        String status = "MATCHED".equals(outcome) ? "RECONCILED" : "DISCREPANCY";
        jdbc.update(
                """
                UPDATE reporting.payment_facts
                SET status = ?, reconcile_outcome = ?, updated_at = ?
                WHERE payment_id = ?
                """,
                status,
                outcome,
                Timestamp.from(at),
                paymentId
        );
    }

    @Override
    public DashboardResponse dashboard(Instant startOfDay, Instant endOfDay) {
        Long placed = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM reporting.order_facts
                WHERE placed_at >= ? AND placed_at < ? AND status <> 'CANCELLED'
                """,
                Long.class,
                Timestamp.from(startOfDay),
                Timestamp.from(endOfDay)
        );
        Long delivered = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM reporting.order_facts
                WHERE delivered_at >= ? AND delivered_at < ?
                """,
                Long.class,
                Timestamp.from(startOfDay),
                Timestamp.from(endOfDay)
        );
        Long sales = jdbc.queryForObject(
                """
                SELECT COALESCE(SUM(total_minor), 0) FROM reporting.order_facts
                WHERE placed_at >= ? AND placed_at < ? AND status <> 'CANCELLED'
                """,
                Long.class,
                Timestamp.from(startOfDay),
                Timestamp.from(endOfDay)
        );
        Long openCodCount = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM reporting.payment_facts
                WHERE method = 'COD' AND status = 'PAYMENT_DUE'
                """,
                Long.class
        );
        Long openCodMinor = jdbc.queryForObject(
                """
                SELECT COALESCE(SUM(amount_due_minor), 0) FROM reporting.payment_facts
                WHERE method = 'COD' AND status = 'PAYMENT_DUE'
                """,
                Long.class
        );
        Long pendingCount = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM reporting.payment_facts
                WHERE method = 'COD' AND status = 'COLLECTED_PENDING_RECONCILIATION'
                """,
                Long.class
        );
        Long pendingMinor = jdbc.queryForObject(
                """
                SELECT COALESCE(SUM(COALESCE(amount_collected_minor, amount_due_minor)), 0)
                FROM reporting.payment_facts
                WHERE method = 'COD' AND status = 'COLLECTED_PENDING_RECONCILIATION'
                """,
                Long.class
        );
        Long discrepancy = jdbc.queryForObject(
                """
                SELECT COUNT(*) FROM reporting.payment_facts
                WHERE method = 'COD' AND status = 'DISCREPANCY'
                """,
                Long.class
        );
        return new DashboardResponse(
                placed == null ? 0 : placed,
                delivered == null ? 0 : delivered,
                sales == null ? 0 : sales,
                openCodCount == null ? 0 : openCodCount,
                openCodMinor == null ? 0 : openCodMinor,
                pendingCount == null ? 0 : pendingCount,
                pendingMinor == null ? 0 : pendingMinor,
                discrepancy == null ? 0 : discrepancy,
                "USD"
        );
    }

    @Override
    public List<DailySalesResponse> salesByDay(Instant fromInclusive, int days) {
        return jdbc.query(
                """
                SELECT CAST(placed_at AS DATE) AS day,
                       COUNT(*) AS order_count,
                       COALESCE(SUM(total_minor), 0) AS sales_minor
                FROM reporting.order_facts
                WHERE placed_at >= ? AND status <> 'CANCELLED'
                GROUP BY CAST(placed_at AS DATE)
                ORDER BY day DESC
                LIMIT ?
                """,
                (rs, rowNum) -> new DailySalesResponse(
                        rs.getObject("day", LocalDate.class),
                        rs.getLong("order_count"),
                        rs.getLong("sales_minor"),
                        "USD"
                ),
                Timestamp.from(fromInclusive),
                days
        );
    }

    @Override
    public List<CodReportRow> openCod(int limit) {
        return jdbc.query(
                """
                SELECT payment_id, order_id, order_number, status, amount_due_minor,
                       amount_collected_minor, reconcile_outcome, updated_at
                FROM reporting.payment_facts
                WHERE method = 'COD'
                  AND status IN ('PAYMENT_DUE', 'COLLECTED_PENDING_RECONCILIATION', 'DISCREPANCY')
                ORDER BY updated_at DESC
                LIMIT ?
                """,
                (rs, rowNum) -> new CodReportRow(
                        (UUID) rs.getObject("payment_id"),
                        (UUID) rs.getObject("order_id"),
                        rs.getString("order_number"),
                        rs.getString("status"),
                        rs.getLong("amount_due_minor"),
                        (Long) rs.getObject("amount_collected_minor"),
                        rs.getString("reconcile_outcome"),
                        rs.getTimestamp("updated_at").toInstant()
                ),
                limit
        );
    }

    @Override
    public List<OutboxMessage> findHistory(Set<String> eventTypes, int limit) {
        if (eventTypes.isEmpty()) {
            return List.of();
        }
        String placeholders = eventTypes.stream().map(t -> "?").collect(Collectors.joining(","));
        Object[] args = new Object[eventTypes.size() + 1];
        int i = 0;
        for (String type : eventTypes) {
            args[i++] = type;
        }
        args[i] = limit;
        return jdbc.query(
                """
                SELECT id, aggregate_type, aggregate_id, event_type, payload, occurred_at
                FROM shared.outbox_events
                WHERE event_type IN (%s)
                ORDER BY occurred_at
                LIMIT ?
                """.formatted(placeholders),
                (rs, rowNum) -> new OutboxMessage(
                        (UUID) rs.getObject("id"),
                        rs.getString("aggregate_type"),
                        rs.getString("aggregate_id"),
                        rs.getString("event_type"),
                        rs.getString("payload"),
                        rs.getTimestamp("occurred_at").toInstant()
                ),
                args
        );
    }
}
