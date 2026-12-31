package com.littleindiaexpress.catalogue.infrastructure.persistence.adapter;

import com.littleindiaexpress.catalogue.application.port.out.CategoryRepository;
import com.littleindiaexpress.catalogue.application.port.out.ProductRepository;
import com.littleindiaexpress.catalogue.domain.model.Category;
import com.littleindiaexpress.catalogue.domain.model.Product;
import com.littleindiaexpress.catalogue.domain.model.ProductStatus;
import com.littleindiaexpress.catalogue.domain.model.ProductVariant;
import com.littleindiaexpress.catalogue.domain.model.Sku;
import com.littleindiaexpress.catalogue.domain.model.Slug;
import com.littleindiaexpress.catalogue.infrastructure.persistence.entity.CategoryEntity;
import com.littleindiaexpress.catalogue.infrastructure.persistence.entity.ProductEntity;
import com.littleindiaexpress.catalogue.infrastructure.persistence.entity.ProductVariantEntity;
import com.littleindiaexpress.catalogue.infrastructure.persistence.repository.CategoryJpaRepository;
import com.littleindiaexpress.catalogue.infrastructure.persistence.repository.ProductJpaRepository;
import com.littleindiaexpress.catalogue.infrastructure.persistence.repository.ProductVariantJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class CataloguePersistenceAdapter implements CategoryRepository, ProductRepository {

    private final CategoryJpaRepository categories;
    private final ProductJpaRepository products;
    private final ProductVariantJpaRepository variants;

    public CataloguePersistenceAdapter(
            CategoryJpaRepository categories,
            ProductJpaRepository products,
            ProductVariantJpaRepository variants
    ) {
        this.categories = categories;
        this.products = products;
        this.variants = variants;
    }

    @Override
    public void save(Category category) {
        categories.save(new CategoryEntity(
                category.id(),
                category.name(),
                category.slug().value(),
                category.createdAt()
        ));
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return categories.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Category> findBySlug(Slug slug) {
        return categories.findBySlug(slug.value()).map(this::toDomain);
    }

    @Override
    public List<Category> findAll() {
        return categories.findAllByOrderByNameAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public void save(Product product) {
        products.save(new ProductEntity(
                product.id(),
                product.categoryId(),
                product.name(),
                product.slug().value(),
                product.description(),
                product.imageUrl(),
                product.status(),
                product.createdAt(),
                product.updatedAt()
        ));
        variants.saveAll(product.variants().stream()
                .map(variant -> new ProductVariantEntity(
                        variant.id(),
                        variant.productId(),
                        variant.sku().value(),
                        variant.label(),
                        variant.createdAt()
                ))
                .toList());
    }

    @Override
    public Optional<Product> findProductById(UUID id) {
        return products.findById(id).map(entity -> withVariants(List.of(entity)).get(0));
    }

    @Override
    public Optional<Product> findByVariantId(UUID variantId) {
        return variants.findById(variantId).flatMap(variant -> findProductById(variant.getProductId()));
    }

    @Override
    public List<Product> findByVariantIds(Collection<UUID> variantIds) {
        Set<UUID> productIds = variants.findAllById(variantIds).stream()
                .map(ProductVariantEntity::getProductId)
                .collect(Collectors.toSet());
        return withVariants(products.findAllById(productIds));
    }

    @Override
    public List<Product> findProductsByIds(Collection<UUID> ids) {
        return withVariants(products.findAllById(ids));
    }

    @Override
    public List<Product> findAllProducts() {
        return withVariants(products.findAllByOrderByNameAsc());
    }

    @Override
    public List<Product> findByStatus(ProductStatus status, UUID categoryId) {
        List<ProductEntity> entities = categoryId == null
                ? products.findByStatusOrderByNameAsc(status)
                : products.findByStatusAndCategoryIdOrderByNameAsc(status, categoryId);
        return withVariants(entities);
    }

    @Override
    public List<Product> findByStatus(ProductStatus status, UUID categoryId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("name").ascending());
        List<ProductEntity> entities = categoryId == null
                ? products.findByStatus(status, pageable).getContent()
                : products.findByStatusAndCategoryId(status, categoryId, pageable).getContent();
        return withVariants(entities);
    }

    @Override
    public long countByStatus(ProductStatus status, UUID categoryId) {
        return categoryId == null
                ? products.countByStatus(status)
                : products.countByStatusAndCategoryId(status, categoryId);
    }

    @Override
    public Map<UUID, Long> countPublishedByCategory() {
        Map<UUID, Long> counts = new HashMap<>();
        for (Object[] row : products.countByStatusGroupedByCategory(ProductStatus.PUBLISHED)) {
            counts.put((UUID) row[0], (Long) row[1]);
        }
        return counts;
    }

    @Override
    public List<String> findPublishedNames() {
        return products.findNamesByStatus(ProductStatus.PUBLISHED);
    }

    @Override
    public Optional<Product> findProductBySlug(Slug slug) {
        return products.findBySlug(slug.value()).map(entity -> withVariants(List.of(entity)).get(0));
    }

    @Override
    public Optional<Product> findProductBySku(Sku sku) {
        return variants.findBySku(sku.value()).flatMap(variant -> findProductById(variant.getProductId()));
    }

    @Override
    public boolean slugExists(Slug slug) {
        return products.existsBySlug(slug.value());
    }

    @Override
    public boolean skuExists(Sku sku) {
        return variants.existsBySku(sku.value());
    }

    private List<Product> withVariants(List<ProductEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<ProductVariant>> byProduct = variants
                .findByProductIdInOrderByCreatedAtAsc(entities.stream().map(ProductEntity::getId).toList())
                .stream()
                .map(this::toDomain)
                .collect(Collectors.groupingBy(ProductVariant::productId));
        return entities.stream()
                .map(entity -> Product.restore(
                        entity.getId(),
                        entity.getCategoryId(),
                        entity.getName(),
                        new Slug(entity.getSlug()),
                        entity.getDescription(),
                        entity.getImageUrl(),
                        entity.getStatus(),
                        byProduct.getOrDefault(entity.getId(), List.of()),
                        entity.getCreatedAt(),
                        entity.getUpdatedAt()
                ))
                .toList();
    }

    private Category toDomain(CategoryEntity entity) {
        return new Category(entity.getId(), entity.getName(), new Slug(entity.getSlug()), entity.getCreatedAt());
    }

    private ProductVariant toDomain(ProductVariantEntity entity) {
        return new ProductVariant(
                entity.getId(),
                entity.getProductId(),
                new Sku(entity.getSku()),
                entity.getLabel(),
                entity.getCreatedAt()
        );
    }
}
