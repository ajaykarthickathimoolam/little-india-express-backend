package com.littleindiaexpress.payment.infrastructure.persistence.repository;

import com.littleindiaexpress.payment.domain.model.PaymentStatus;
import com.littleindiaexpress.payment.infrastructure.persistence.entity.PaymentEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentJpaRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findByOrderId(UUID orderId);

    List<PaymentEntity> findAllByOrderByUpdatedAtDesc(Limit limit);

    List<PaymentEntity> findByStatusOrderByUpdatedAtDesc(PaymentStatus status, Limit limit);
}
