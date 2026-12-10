package com.littleindiaexpress.payment.infrastructure.persistence.repository;

import com.littleindiaexpress.payment.infrastructure.persistence.entity.CashHandoverEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CashHandoverJpaRepository extends JpaRepository<CashHandoverEntity, UUID> {

    Optional<CashHandoverEntity> findByPaymentId(UUID paymentId);

    List<CashHandoverEntity> findByPaymentIdIn(Collection<UUID> paymentIds);
}
