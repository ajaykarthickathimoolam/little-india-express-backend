package com.littleindiaexpress.customer.infrastructure.persistence.repository;

import com.littleindiaexpress.customer.infrastructure.persistence.entity.CustomerEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerJpaRepository extends JpaRepository<CustomerEntity, UUID> {

    Optional<CustomerEntity> findByUserId(UUID userId);

    List<CustomerEntity> findAllByOrderByFullNameAsc();
}
