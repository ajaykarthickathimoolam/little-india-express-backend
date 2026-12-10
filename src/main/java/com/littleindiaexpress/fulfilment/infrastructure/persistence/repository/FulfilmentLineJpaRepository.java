package com.littleindiaexpress.fulfilment.infrastructure.persistence.repository;

import com.littleindiaexpress.fulfilment.infrastructure.persistence.entity.FulfilmentLineEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface FulfilmentLineJpaRepository extends JpaRepository<FulfilmentLineEntity, UUID> {

    List<FulfilmentLineEntity> findByFulfilmentIdInOrderByProductNameAsc(Collection<UUID> fulfilmentIds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from FulfilmentLineEntity line where line.fulfilmentId = :fulfilmentId")
    void deleteByFulfilmentId(@Param("fulfilmentId") UUID fulfilmentId);
}
