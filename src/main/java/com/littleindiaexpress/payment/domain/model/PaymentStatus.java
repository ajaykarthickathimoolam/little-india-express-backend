package com.littleindiaexpress.payment.domain.model;

public enum PaymentStatus {
    PAYMENT_DUE,
    AUTHORIZED,
    COLLECTED_PENDING_RECONCILIATION,
    RECONCILED,
    DISCREPANCY
}
