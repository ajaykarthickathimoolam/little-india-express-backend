package com.littleindiaexpress.payment.infrastructure.persistence.repository;

import com.littleindiaexpress.payment.infrastructure.persistence.entity.CodReconciliationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CodReconciliationJpaRepository extends JpaRepository<CodReconciliationEntity, UUID> {

    Optional<CodReconciliationEntity> findByPaymentId(UUID paymentId);

    List<CodReconciliationEntity> findByPaymentIdIn(Collection<UUID> paymentIds);
}
