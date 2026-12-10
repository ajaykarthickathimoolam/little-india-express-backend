package com.littleindiaexpress.ordering.infrastructure.persistence.repository;

import com.littleindiaexpress.ordering.infrastructure.persistence.entity.OrderLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OrderLineJpaRepository extends JpaRepository<OrderLineEntity, UUID> {

    List<OrderLineEntity> findByOrderIdInOrderByLineNumberAsc(Collection<UUID> orderIds);
}
