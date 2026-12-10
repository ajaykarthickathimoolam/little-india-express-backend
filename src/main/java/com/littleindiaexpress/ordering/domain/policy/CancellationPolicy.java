package com.littleindiaexpress.ordering.domain.policy;

import com.littleindiaexpress.ordering.domain.exception.InvalidOrderStateException;
import com.littleindiaexpress.ordering.domain.model.OrderActor;
import com.littleindiaexpress.ordering.domain.model.OrderStatus;

/** Shoppers can cancel until the store confirms. Staff can also cancel a confirmed order. */
public class CancellationPolicy {

    public void assertCancellable(OrderStatus status, OrderActor actor) {
        switch (status) {
            case PLACED -> {
            }
            case CONFIRMED -> {
                if (!actor.staff()) {
                    throw new InvalidOrderStateException(
                            "The store has confirmed this order. Contact the store to cancel it.");
                }
            }
            case CANCELLED -> throw new InvalidOrderStateException("This order is already cancelled");
        }
    }
}
