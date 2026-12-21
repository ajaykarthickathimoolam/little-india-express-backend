package com.littleindiaexpress.catalogue.infrastructure.persistence.repository;

import com.littleindiaexpress.catalogue.infrastructure.persistence.entity.ComboItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ComboItemJpaRepository extends JpaRepository<ComboItemEntity, UUID> {

    List<ComboItemEntity> findByComboProductIdOrderByCreatedAtAsc(UUID comboProductId);

    List<ComboItemEntity> findByComboProductIdInOrderByCreatedAtAsc(Collection<UUID> comboProductIds);
}
