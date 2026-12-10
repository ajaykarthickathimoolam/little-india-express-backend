package com.littleindiaexpress.customer.infrastructure.persistence.repository;

import com.littleindiaexpress.customer.infrastructure.persistence.entity.AddressEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AddressJpaRepository extends JpaRepository<AddressEntity, UUID> {

    List<AddressEntity> findByCustomerIdOrderByCreatedAtAsc(UUID customerId);
}
