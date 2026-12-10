package com.littleindiaexpress.ordering.application.port.in;

import com.littleindiaexpress.ordering.application.command.PlaceOrderCommand;
import com.littleindiaexpress.ordering.application.dto.OrderResponse;

public interface PlaceOrderUseCase {

    /** Placing again with the same idempotency key returns the first order instead of a second one. */
    OrderResponse place(PlaceOrderCommand command);
}
