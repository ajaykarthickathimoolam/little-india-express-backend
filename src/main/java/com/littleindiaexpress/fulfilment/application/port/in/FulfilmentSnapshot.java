package com.littleindiaexpress.fulfilment.application.port.in;

import java.util.UUID;

public record FulfilmentSnapshot(
        UUID fulfilmentId,
        UUID orderId,
        String orderNumber,
        String status
) {

    public boolean readyForDispatch() {
        return "READY_FOR_DISPATCH".equals(status);
    }
}
