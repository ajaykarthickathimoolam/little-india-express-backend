package com.littleindiaexpress.catalogue.application.port.out;

import com.littleindiaexpress.catalogue.domain.model.Product;
import com.littleindiaexpress.catalogue.domain.model.ProductStatus;
import com.littleindiaexpress.catalogue.domain.model.Sku;
import com.littleindiaexpress.catalogue.domain.model.Slug;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepository {

    void save(Product product);

    Optional<Product> findProductById(UUID id);

    List<Product> findProductsByIds(Collection<UUID> ids);

    Optional<Product> findByVariantId(UUID variantId);

    List<Product> findByVariantIds(Collection<UUID> variantIds);

    List<Product> findAllProducts();

    List<Product> findByStatus(ProductStatus status, UUID categoryId);

    List<Product> findByStatus(ProductStatus status, UUID categoryId, int page, int size);

    long countByStatus(ProductStatus status, UUID categoryId);

    Map<UUID, Long> countPublishedByCategory();

    List<String> findPublishedNames();

    Optional<Product> findProductBySlug(Slug slug);

    Optional<Product> findProductBySku(Sku sku);

    boolean slugExists(Slug slug);

    boolean skuExists(Sku sku);
}
