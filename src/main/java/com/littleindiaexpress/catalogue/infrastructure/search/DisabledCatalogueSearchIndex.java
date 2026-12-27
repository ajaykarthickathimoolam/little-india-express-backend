package com.littleindiaexpress.catalogue.infrastructure.search;

import com.littleindiaexpress.catalogue.application.dto.ProductResponse;
import com.littleindiaexpress.catalogue.application.port.out.CatalogueSearchIndex;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "lie.search.enabled", havingValue = "false", matchIfMissing = true)
public class DisabledCatalogueSearchIndex implements CatalogueSearchIndex {

    @Override
    public boolean available() {
        return false;
    }

    @Override
    public void upsert(ProductResponse product, String categoryName, String categorySlug) {
        // Search is off; Postgres remains the catalogue source of truth.
    }

    @Override
    public void delete(UUID productId) {
        // Search is off.
    }

    @Override
    public Optional<List<UUID>> search(String query, String categorySlug) {
        return Optional.empty();
    }

    @Override
    public void reset() {
        // Search is off.
    }
}
