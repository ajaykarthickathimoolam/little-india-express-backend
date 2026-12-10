package com.littleindiaexpress.ordering.infrastructure.persistence.repository;

import com.littleindiaexpress.ordering.domain.model.OrderStatus;
import com.littleindiaexpress.ordering.infrastructure.persistence.entity.OrderEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {

    @Query(value = "SELECT nextval('ordering.order_number_seq')", nativeQuery = true)
    long nextOrderNumber();

    Optional<OrderEntity> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);

    List<OrderEntity> findByUserIdOrderByPlacedAtDesc(UUID userId);

    List<OrderEntity> findAllByOrderByPlacedAtDesc(Limit limit);

    List<OrderEntity> findByStatusOrderByPlacedAtDesc(OrderStatus status, Limit limit);
}
