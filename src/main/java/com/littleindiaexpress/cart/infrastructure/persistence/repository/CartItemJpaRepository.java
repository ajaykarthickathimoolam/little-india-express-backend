package com.littleindiaexpress.cart.infrastructure.persistence.repository;

import com.littleindiaexpress.cart.infrastructure.persistence.entity.CartItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CartItemJpaRepository extends JpaRepository<CartItemEntity, UUID> {

    List<CartItemEntity> findByCartIdOrderByAddedAtAscIdAsc(UUID cartId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from CartItemEntity item where item.cartId = :cartId")
    void deleteByCartId(@Param("cartId") UUID cartId);
}
