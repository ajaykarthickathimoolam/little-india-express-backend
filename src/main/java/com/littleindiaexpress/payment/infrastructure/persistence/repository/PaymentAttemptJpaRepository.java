package com.littleindiaexpress.payment.infrastructure.persistence.repository;

import com.littleindiaexpress.payment.infrastructure.persistence.entity.PaymentAttemptEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentAttemptJpaRepository extends JpaRepository<PaymentAttemptEntity, UUID> {

    Optional<PaymentAttemptEntity> findFirstByPaymentIdOrderByAttemptedAtDesc(UUID paymentId);

    List<PaymentAttemptEntity> findByPaymentIdIn(Collection<UUID> paymentIds);
}
