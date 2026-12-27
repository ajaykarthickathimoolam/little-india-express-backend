package com.littleindiaexpress.catalogue.infrastructure.persistence.adapter;

import com.littleindiaexpress.catalogue.application.port.out.ComboItemRepository;
import com.littleindiaexpress.catalogue.domain.model.ComboItem;
import com.littleindiaexpress.catalogue.infrastructure.persistence.entity.ComboItemEntity;
import com.littleindiaexpress.catalogue.infrastructure.persistence.repository.ComboItemJpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public class ComboItemPersistenceAdapter implements ComboItemRepository {

    private final ComboItemJpaRepository items;

    public ComboItemPersistenceAdapter(ComboItemJpaRepository items) {
        this.items = items;
    }

    @Override
    public void saveAll(List<ComboItem> comboItems) {
        items.saveAll(comboItems.stream()
                .map(item -> new ComboItemEntity(
                        item.id(),
                        item.comboProductId(),
                        item.componentVariantId(),
                        item.quantity(),
                        item.createdAt()
                ))
                .toList());
    }

    @Override
    public List<ComboItem> findByComboProductId(UUID comboProductId) {
        return items.findByComboProductIdOrderByCreatedAtAsc(comboProductId).stream().map(this::toDomain).toList();
    }

    @Override
    public List<ComboItem> findByComboProductIds(Collection<UUID> comboProductIds) {
        if (comboProductIds.isEmpty()) {
            return List.of();
        }
        return items.findByComboProductIdInOrderByCreatedAtAsc(comboProductIds).stream().map(this::toDomain).toList();
    }

    private ComboItem toDomain(ComboItemEntity entity) {
        return new ComboItem(
                entity.getId(),
                entity.getComboProductId(),
                entity.getComponentVariantId(),
                entity.getQuantity(),
                entity.getCreatedAt()
        );
    }
}
