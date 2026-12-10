package com.littleindiaexpress.payment.application.port.in;

import com.littleindiaexpress.payment.application.dto.PaymentResponse;

import java.util.UUID;

public interface CreatePaymentUseCase {

    /**
     * Creates the payment for a newly placed order. COD is checked against the active policy.
     * ONLINE is authorized immediately with the local stub. Repeating for the same order returns the existing payment.
     */
    PaymentResponse createForOrder(
            UUID orderId,
            String orderNumber,
            long amountMinor,
            String currency,
            String region,
            String method
    );
}
