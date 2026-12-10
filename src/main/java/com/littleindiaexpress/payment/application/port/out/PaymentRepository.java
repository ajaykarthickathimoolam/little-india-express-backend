package com.littleindiaexpress.payment.application.port.out;

import com.littleindiaexpress.payment.domain.model.CashHandover;
import com.littleindiaexpress.payment.domain.model.CodCollection;
import com.littleindiaexpress.payment.domain.model.CodPolicy;
import com.littleindiaexpress.payment.domain.model.CodReconciliation;
import com.littleindiaexpress.payment.domain.model.Payment;
import com.littleindiaexpress.payment.domain.model.PaymentAttempt;
import com.littleindiaexpress.payment.domain.model.PaymentStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository {

    Optional<CodPolicy> findActivePolicy(String code);

    void insert(Payment payment);

    void update(Payment payment);

    void insertAttempt(UUID paymentId, PaymentAttempt attempt);

    void insertCollection(UUID paymentId, CodCollection collection);

    void insertHandover(UUID paymentId, CashHandover handover);

    void insertReconciliation(UUID paymentId, CodReconciliation reconciliation);

    Optional<Payment> findById(UUID paymentId);

    Optional<Payment> findByOrderId(UUID orderId);

    List<Payment> findRecent(PaymentStatus status, int limit);
}
