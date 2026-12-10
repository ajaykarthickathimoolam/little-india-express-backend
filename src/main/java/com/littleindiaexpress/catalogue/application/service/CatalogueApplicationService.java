package com.littleindiaexpress.catalogue.application.service;

import com.littleindiaexpress.catalogue.application.command.AddVariantCommand;
import com.littleindiaexpress.catalogue.application.command.CreateCategoryCommand;
import com.littleindiaexpress.catalogue.application.command.CreateProductCommand;
import com.littleindiaexpress.catalogue.application.dto.CategoryResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductResponse;
import com.littleindiaexpress.catalogue.application.dto.VariantResponse;
import com.littleindiaexpress.catalogue.application.port.in.BrowseCatalogueUseCase;
import com.littleindiaexpress.catalogue.application.port.in.CatalogueWriteUseCase;
import com.littleindiaexpress.catalogue.application.port.in.FindVariantUseCase;
import com.littleindiaexpress.catalogue.application.port.in.ManageCatalogueUseCase;
import com.littleindiaexpress.catalogue.application.port.in.VariantSummary;
import com.littleindiaexpress.catalogue.application.port.out.CategoryRepository;
import com.littleindiaexpress.catalogue.application.port.out.ProductRepository;
import com.littleindiaexpress.catalogue.domain.event.ProductPublished;
import com.littleindiaexpress.catalogue.domain.exception.SkuAlreadyExistsException;
import com.littleindiaexpress.catalogue.domain.exception.SlugAlreadyExistsException;
import com.littleindiaexpress.catalogue.domain.model.Category;
import com.littleindiaexpress.catalogue.domain.model.Product;
import com.littleindiaexpress.catalogue.domain.model.ProductStatus;
import com.littleindiaexpress.catalogue.domain.model.ProductVariant;
import com.littleindiaexpress.catalogue.domain.model.Sku;
import com.littleindiaexpress.catalogue.domain.model.Slug;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class CatalogueApplicationService
        implements BrowseCatalogueUseCase, ManageCatalogueUseCase, FindVariantUseCase, CatalogueWriteUseCase {

    private final CategoryRepository categories;
    private final ProductRepository products;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    public CatalogueApplicationService(
            CategoryRepository categories,
            ProductRepository products,
            OutboxWriter outboxWriter,
            Clock clock
    ) {
        this.categories = categories;
        this.products = products;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> categories() {
        return categories.findAll().stream().map(this::toCategory).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> publishedProducts(String categorySlug) {
        UUID categoryId = null;
        if (categorySlug != null && !categorySlug.isBlank()) {
            Optional<Category> category = categories.findBySlug(Slug.from(categorySlug));
            if (category.isEmpty()) {
                return List.of();
            }
            categoryId = category.get().id();
        }
        return products.findByStatus(ProductStatus.PUBLISHED, categoryId).stream().map(this::toProduct).toList();
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(CreateCategoryCommand command) {
        Category category = Category.create(UUID.randomUUID(), command.name(), clock.instant());
        if (categories.findBySlug(category.slug()).isPresent()) {
            throw new SlugAlreadyExistsException("category", category.slug());
        }
        categories.save(category);
        return toCategory(category);
    }

    @Override
    @Transactional
    public ProductResponse createProduct(CreateProductCommand command) {
        if (command.categoryId() == null || categories.findById(command.categoryId()).isEmpty()) {
            throw new ResourceNotFoundException("Category " + command.categoryId() + " was not found");
        }
        Product product = Product.draft(
                UUID.randomUUID(),
                command.categoryId(),
                command.name(),
                command.description(),
                command.imageUrl(),
                clock.instant()
        );
        if (products.slugExists(product.slug())) {
            throw new SlugAlreadyExistsException("product", product.slug());
        }
        products.save(product);
        return toProduct(product);
    }

    @Override
    @Transactional
    public ProductResponse addVariant(UUID productId, AddVariantCommand command) {
        return toProduct(addVariantEntity(productId, command.sku(), command.label()));
    }

    @Override
    @Transactional
    public ProductResponse publish(UUID productId) {
        return toProduct(publishEntity(productId));
    }

    @Override
    @Transactional
    public CategoryRef ensureCategory(String name) {
        Category candidate = Category.create(UUID.randomUUID(), name, clock.instant());
        Category category = categories.findBySlug(candidate.slug()).orElseGet(() -> {
            categories.save(candidate);
            return candidate;
        });
        return new CategoryRef(category.id(), category.name());
    }

    @Override
    @Transactional
    public ProductRef ensureProduct(UUID categoryId, String name, String description, String imageUrl) {
        if (categoryId == null || categories.findById(categoryId).isEmpty()) {
            throw new ResourceNotFoundException("Category " + categoryId + " was not found");
        }
        Slug slug = Slug.from(name == null ? "" : name.trim());
        Optional<Product> existing = products.findProductBySlug(slug);
        if (existing.isPresent()) {
            Product product = existing.get();
            if (!product.categoryId().equals(categoryId)) {
                throw new SlugAlreadyExistsException("product", slug);
            }
            return toProductRef(product);
        }
        Product product = Product.draft(UUID.randomUUID(), categoryId, name, description, imageUrl, clock.instant());
        products.save(product);
        return toProductRef(product);
    }

    @Override
    @Transactional
    public ProductRef addVariant(UUID productId, String sku, String label) {
        return toProductRef(addVariantEntity(productId, sku, label));
    }

    @Override
    @Transactional
    public ProductRef publishProduct(UUID productId) {
        return toProductRef(publishEntity(productId));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductRef> findProductBySku(String sku) {
        return products.findProductBySku(Sku.of(sku)).map(this::toProductRef);
    }

    private Product addVariantEntity(UUID productId, String skuRaw, String label) {
        Product product = requireProduct(productId);
        Sku sku = Sku.of(skuRaw);
        if (products.skuExists(sku)) {
            throw new SkuAlreadyExistsException(sku);
        }
        product.addVariant(UUID.randomUUID(), sku, label, clock.instant());
        products.save(product);
        return product;
    }

    private Product publishEntity(UUID productId) {
        Product product = requireProduct(productId);
        ProductPublished event = product.publish(clock.instant());
        products.save(product);
        outboxWriter.append(event, "Product", product.id().toString());
        return product;
    }

    private ProductRef toProductRef(Product product) {
        return new ProductRef(
                product.id(),
                product.name(),
                product.status().name(),
                product.variants().stream()
                        .map(variant -> new VariantRef(variant.id(), variant.sku().value(), variant.label()))
                        .toList()
        );
    }

    @Override
    @Transactional
    public ProductResponse archive(UUID productId) {
        Product product = requireProduct(productId);
        Instant now = clock.instant();
        product.archive(now);
        products.save(product);
        return toProduct(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> allProducts() {
        return products.findAllProducts().stream().map(this::toProduct).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VariantSummary> findVariant(UUID variantId) {
        return products.findByVariantId(variantId).flatMap(product -> product.variants().stream()
                .filter(variant -> variant.id().equals(variantId))
                .findFirst()
                .map(variant -> toSummary(product, variant)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VariantSummary> findVariants(Collection<UUID> variantIds) {
        if (variantIds.isEmpty()) {
            return List.of();
        }
        Set<UUID> wanted = Set.copyOf(variantIds);
        return products.findByVariantIds(wanted).stream()
                .flatMap(product -> product.variants().stream()
                        .filter(variant -> wanted.contains(variant.id()))
                        .map(variant -> toSummary(product, variant)))
                .toList();
    }

    private VariantSummary toSummary(Product product, ProductVariant variant) {
        return new VariantSummary(
                variant.id(),
                product.id(),
                variant.sku().value(),
                variant.label(),
                product.name(),
                product.status().name(),
                product.imageUrl()
        );
    }

    private Product requireProduct(UUID productId) {
        return products.findProductById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product " + productId + " was not found"));
    }

    private CategoryResponse toCategory(Category category) {
        return new CategoryResponse(category.id(), category.name(), category.slug().value());
    }

    private ProductResponse toProduct(Product product) {
        return new ProductResponse(
                product.id(),
                product.categoryId(),
                product.name(),
                product.slug().value(),
                product.description(),
                product.imageUrl(),
                product.status().name(),
                product.variants().stream()
                        .map(variant -> new VariantResponse(variant.id(), variant.sku().value(), variant.label()))
                        .toList()
        );
    }
}
