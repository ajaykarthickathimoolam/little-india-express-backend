package com.littleindiaexpress.payment.application.port.in;

import java.util.List;
import java.util.UUID;

public interface ManageCodUseCase {

    List<PaymentResponse> list(String status, int limit);

    PaymentResponse handOver(UUID paymentId, UUID staffUserId, String receivedBy);

    PaymentResponse reconcile(UUID paymentId, UUID staffUserId, long actualMinor, String note);
}
