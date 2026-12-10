package com.littleindiaexpress.catalogue.application.port.in;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CatalogueWriteUseCase {

    CategoryRef ensureCategory(String name);

    ProductRef ensureProduct(UUID categoryId, String name, String description, String imageUrl);

    ProductRef addVariant(UUID productId, String sku, String label);

    ProductRef publishProduct(UUID productId);

    Optional<ProductRef> findProductBySku(String sku);

    record CategoryRef(UUID categoryId, String name) {
    }

    record VariantRef(UUID variantId, String sku, String label) {
    }

    record ProductRef(UUID productId, String name, String status, List<VariantRef> variants) {
    }
}
