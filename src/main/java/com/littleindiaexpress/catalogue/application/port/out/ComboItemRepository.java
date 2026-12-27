package com.littleindiaexpress.catalogue.application.port.out;

import com.littleindiaexpress.catalogue.domain.model.ComboItem;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ComboItemRepository {

    void saveAll(List<ComboItem> items);

    List<ComboItem> findByComboProductId(UUID comboProductId);

    List<ComboItem> findByComboProductIds(Collection<UUID> comboProductIds);
}
