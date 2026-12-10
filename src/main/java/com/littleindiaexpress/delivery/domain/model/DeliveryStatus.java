package com.littleindiaexpress.delivery.domain.model;

public enum DeliveryStatus {
    PENDING_ASSIGNMENT,
    ASSIGNED,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED;

    public boolean isTerminal() {
        return this == DELIVERED || this == FAILED;
    }
}
