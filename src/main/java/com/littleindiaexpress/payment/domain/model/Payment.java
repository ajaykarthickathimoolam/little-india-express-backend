package com.littleindiaexpress.payment.domain.model;

import com.littleindiaexpress.payment.domain.exception.InvalidPaymentStateException;
import com.littleindiaexpress.shared.kernel.domain.Money;

import java.time.Instant;
import java.util.UUID;

public final class Payment {

    private final UUID id;
    private final UUID orderId;
    private final String orderNumber;
    private final PaymentMethod method;
    private final Money amountDue;
    private final String region;
    private final Long version;
    private final Instant createdAt;
    private PaymentStatus status;
    private Money amountCollected;
    private Instant updatedAt;
    private CodCollection collection;
    private CashHandover handover;
    private CodReconciliation reconciliation;
    private PaymentAttempt latestAttempt;

    private Payment(
            UUID id,
            UUID orderId,
            String orderNumber,
            PaymentMethod method,
            PaymentStatus status,
            Money amountDue,
            Money amountCollected,
            String region,
            Long version,
            Instant createdAt,
            Instant updatedAt,
            CodCollection collection,
            CashHandover handover,
            CodReconciliation reconciliation,
            PaymentAttempt latestAttempt
    ) {
        this.id = id;
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.method = method;
        this.status = status;
        this.amountDue = amountDue;
        this.amountCollected = amountCollected;
        this.region = region;
        this.version = version;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.collection = collection;
        this.handover = handover;
        this.reconciliation = reconciliation;
        this.latestAttempt = latestAttempt;
    }

    public static Payment createDue(
            UUID id,
            UUID orderId,
            String orderNumber,
            PaymentMethod method,
            Money amountDue,
            String region,
            Instant now
    ) {
        if (amountDue.amountMinor() <= 0) {
            throw new InvalidPaymentStateException("Payment amount must be positive");
        }
        return new Payment(
                id,
                orderId,
                orderNumber,
                method,
                PaymentStatus.PAYMENT_DUE,
                amountDue,
                null,
                region == null ? "" : region.trim(),
                null,
                now,
                now,
                null,
                null,
                null,
                null
        );
    }

    public static Payment restore(
            UUID id,
            UUID orderId,
            String orderNumber,
            PaymentMethod method,
            PaymentStatus status,
            Money amountDue,
            Money amountCollected,
            String region,
            Long version,
            Instant createdAt,
            Instant updatedAt,
            CodCollection collection,
            CashHandover handover,
            CodReconciliation reconciliation,
            PaymentAttempt latestAttempt
    ) {
        return new Payment(
                id, orderId, orderNumber, method, status, amountDue, amountCollected, region,
                version, createdAt, updatedAt, collection, handover, reconciliation, latestAttempt
        );
    }

    public PaymentAttempt authorizeOnlineStub(Instant now) {
        if (method != PaymentMethod.ONLINE) {
            throw new InvalidPaymentStateException("Only online payments can be authorized this way");
        }
        if (status == PaymentStatus.AUTHORIZED) {
            return latestAttempt;
        }
        if (status != PaymentStatus.PAYMENT_DUE) {
            throw new InvalidPaymentStateException("This payment can no longer be authorized");
        }
        latestAttempt = PaymentAttempt.succeeded("STUB", "stub-" + id, now);
        status = PaymentStatus.AUTHORIZED;
        updatedAt = now;
        return latestAttempt;
    }

    public CodCollection recordCodCollection(UUID deliveryId, UUID collectedBy, Instant now) {
        if (method != PaymentMethod.COD) {
            throw new InvalidPaymentStateException("Only COD payments collect cash at the door");
        }
        if (status == PaymentStatus.COLLECTED_PENDING_RECONCILIATION
                || status == PaymentStatus.RECONCILED
                || status == PaymentStatus.DISCREPANCY) {
            return collection;
        }
        if (status != PaymentStatus.PAYMENT_DUE) {
            throw new InvalidPaymentStateException("COD cash can only be collected while payment is due");
        }
        collection = new CodCollection(UUID.randomUUID(), deliveryId, amountDue, collectedBy, now);
        amountCollected = amountDue;
        status = PaymentStatus.COLLECTED_PENDING_RECONCILIATION;
        updatedAt = now;
        return collection;
    }

    public CashHandover handOver(UUID staffUserId, String receivedBy, Instant now) {
        if (method != PaymentMethod.COD) {
            throw new InvalidPaymentStateException("Only COD payments have a cash handover");
        }
        if (status != PaymentStatus.COLLECTED_PENDING_RECONCILIATION) {
            throw new InvalidPaymentStateException("Collect the cash before handing it over");
        }
        if (handover != null) {
            return handover;
        }
        String receiver = receivedBy == null ? "" : receivedBy.trim();
        if (receiver.isBlank()) {
            throw new InvalidPaymentStateException("Who received the cash is required");
        }
        Money handed = amountCollected == null ? amountDue : amountCollected;
        handover = new CashHandover(UUID.randomUUID(), handed, staffUserId, receiver, now);
        updatedAt = now;
        return handover;
    }

    public CodReconciliation reconcile(long actualMinor, String note, UUID staffUserId, Instant now) {
        if (method != PaymentMethod.COD) {
            throw new InvalidPaymentStateException("Only COD payments are reconciled");
        }
        if (status == PaymentStatus.RECONCILED || status == PaymentStatus.DISCREPANCY) {
            return reconciliation;
        }
        if (status != PaymentStatus.COLLECTED_PENDING_RECONCILIATION) {
            throw new InvalidPaymentStateException("Collect the cash before reconciling");
        }
        if (handover == null) {
            throw new InvalidPaymentStateException("Hand the cash to finance before reconciling");
        }
        if (actualMinor < 0) {
            throw new InvalidPaymentStateException("Reconciled amount cannot be negative");
        }
        Money expected = amountDue;
        Money actual = Money.usd(actualMinor);
        String outcome;
        if (actualMinor == expected.amountMinor()) {
            outcome = "MATCHED";
            status = PaymentStatus.RECONCILED;
        } else if (actualMinor < expected.amountMinor()) {
            outcome = "SHORT";
            status = PaymentStatus.DISCREPANCY;
        } else {
            outcome = "OVER";
            status = PaymentStatus.DISCREPANCY;
        }
        String why = note == null || note.isBlank() ? null : note.trim();
        if (!"MATCHED".equals(outcome) && why == null) {
            throw new InvalidPaymentStateException("A note is required when the cash does not match");
        }
        reconciliation = new CodReconciliation(
                UUID.randomUUID(), expected, actual, outcome, why, staffUserId, now);
        updatedAt = now;
        return reconciliation;
    }

    public boolean isCod() {
        return method == PaymentMethod.COD;
    }

    public UUID id() {
        return id;
    }

    public UUID orderId() {
        return orderId;
    }

    public String orderNumber() {
        return orderNumber;
    }

    public PaymentMethod method() {
        return method;
    }

    public PaymentStatus status() {
        return status;
    }

    public Money amountDue() {
        return amountDue;
    }

    public Money amountCollected() {
        return amountCollected;
    }

    public String region() {
        return region;
    }

    public Long version() {
        return version;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public CodCollection collection() {
        return collection;
    }

    public CashHandover handover() {
        return handover;
    }

    public CodReconciliation reconciliation() {
        return reconciliation;
    }

    public PaymentAttempt latestAttempt() {
        return latestAttempt;
    }
}
