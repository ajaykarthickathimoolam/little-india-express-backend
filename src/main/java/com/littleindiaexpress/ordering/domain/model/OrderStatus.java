package com.littleindiaexpress.ordering.domain.model;

/** Order lifecycle only. Payment status is owned by the payment module and fulfilment status by fulfilment. */
public enum OrderStatus {
    PLACED,
    CONFIRMED,
    CANCELLED
}
