package com.littleindiaexpress.catalogue.application.port.out;

import com.littleindiaexpress.catalogue.application.dto.ProductResponse;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CatalogueSearchIndex {

    boolean available();

    void upsert(ProductResponse product, String categoryName, String categorySlug);

    void delete(UUID productId);

    Optional<List<UUID>> search(String query, String categorySlug);

    void reset();
}
