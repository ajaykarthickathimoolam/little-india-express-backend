package com.littleindiaexpress.payment.infrastructure.persistence.repository;

import com.littleindiaexpress.payment.infrastructure.persistence.entity.CodPolicyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CodPolicyJpaRepository extends JpaRepository<CodPolicyEntity, UUID> {

    Optional<CodPolicyEntity> findByCodeAndActiveTrue(String code);
}
