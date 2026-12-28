package com.littleindiaexpress.payment.application.port.in;

import java.util.Optional;
import java.util.UUID;

public interface GetPaymentUseCase {

    Optional<PaymentResponse> findByOrderId(UUID orderId);

    PaymentResponse get(UUID paymentId);
}
