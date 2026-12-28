package com.littleindiaexpress.payment.application.port.in;

import java.util.UUID;

public interface RecordCodCollectionUseCase {

    /** Records door collection for a COD payment. No-op (returns existing) if already collected. */
    PaymentResponse recordCollection(UUID orderId, UUID deliveryId, UUID collectedBy);
}
