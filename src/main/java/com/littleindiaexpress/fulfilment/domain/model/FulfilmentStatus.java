package com.littleindiaexpress.fulfilment.domain.model;

public enum FulfilmentStatus {
    STARTED,
    PICKED,
    PACKED,
    READY_FOR_DISPATCH,
    CANCELLED;

    public boolean isOpen() {
        return this != CANCELLED && this != READY_FOR_DISPATCH;
    }

    public boolean canDispatch() {
        return this == READY_FOR_DISPATCH;
    }
}
