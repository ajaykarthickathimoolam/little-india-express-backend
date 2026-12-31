package com.littleindiaexpress.catalogue.application.service;

import com.littleindiaexpress.catalogue.application.command.AddVariantCommand;
import com.littleindiaexpress.catalogue.application.command.CreateCategoryCommand;
import com.littleindiaexpress.catalogue.application.command.CreateProductCommand;
import com.littleindiaexpress.catalogue.application.dto.CategoryResponse;
import com.littleindiaexpress.catalogue.application.dto.ComboItemResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductPageResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductResponse;
import com.littleindiaexpress.catalogue.application.dto.VariantResponse;
import com.littleindiaexpress.catalogue.application.port.in.BrowseCatalogueUseCase;
import com.littleindiaexpress.catalogue.application.port.in.CatalogueWriteUseCase;
import com.littleindiaexpress.catalogue.application.port.in.ComboCatalogueUseCase;
import com.littleindiaexpress.catalogue.application.port.in.ComboPack;
import com.littleindiaexpress.catalogue.application.port.in.FindProductUseCase;
import com.littleindiaexpress.catalogue.application.port.in.FindVariantUseCase;
import com.littleindiaexpress.catalogue.application.port.in.ProductSummary;
import com.littleindiaexpress.catalogue.application.port.in.ManageCatalogueUseCase;
import com.littleindiaexpress.catalogue.application.port.in.SearchIndexUseCase;
import com.littleindiaexpress.catalogue.application.port.in.VariantSummary;
import com.littleindiaexpress.catalogue.application.port.out.CatalogueSearchIndex;
import com.littleindiaexpress.catalogue.application.port.out.CategoryRepository;
import com.littleindiaexpress.catalogue.application.port.out.ComboItemRepository;
import com.littleindiaexpress.catalogue.application.port.out.ProductImageRepository;
import com.littleindiaexpress.catalogue.application.port.out.ProductRepository;
import com.littleindiaexpress.catalogue.domain.event.ProductArchived;
import com.littleindiaexpress.catalogue.domain.event.ProductPublished;
import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;
import com.littleindiaexpress.catalogue.domain.exception.SkuAlreadyExistsException;
import com.littleindiaexpress.catalogue.domain.exception.SlugAlreadyExistsException;
import com.littleindiaexpress.catalogue.domain.model.Category;
import com.littleindiaexpress.catalogue.domain.model.ComboItem;
import com.littleindiaexpress.catalogue.domain.model.Product;
import com.littleindiaexpress.catalogue.domain.model.ProductImage;
import com.littleindiaexpress.catalogue.infrastructure.image.ProductPhotoProcessor;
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
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CatalogueApplicationService
        implements BrowseCatalogueUseCase, ManageCatalogueUseCase, FindVariantUseCase, CatalogueWriteUseCase,
        SearchIndexUseCase, ComboCatalogueUseCase, FindProductUseCase {

    private final CategoryRepository categories;
    private final ProductRepository products;
    private final ProductImageRepository productImages;
    private final ComboItemRepository comboItems;
    private final CatalogueSearchIndex searchIndex;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    public CatalogueApplicationService(
            CategoryRepository categories,
            ProductRepository products,
            ProductImageRepository productImages,
            ComboItemRepository comboItems,
            CatalogueSearchIndex searchIndex,
            OutboxWriter outboxWriter,
            Clock clock
    ) {
        this.categories = categories;
        this.products = products;
        this.productImages = productImages;
        this.comboItems = comboItems;
        this.searchIndex = searchIndex;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> categories() {
        var counts = products.countPublishedByCategory();
        return categories.findAll().stream()
                .map(category -> toCategory(category, counts.getOrDefault(category.id(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductPageResponse publishedProducts(String categorySlug, Integer page, Integer size) {
        int safePage = safePage(page);
        int safeSize = safeSize(size);
        UUID categoryId = categoryId(categorySlug);
        if (categorySlug != null && !categorySlug.isBlank() && categoryId == null) {
            return ProductPageResponse.of(List.of(), safePage, safeSize, 0);
        }
        long total = products.countByStatus(ProductStatus.PUBLISHED, categoryId);
        List<ProductResponse> items = products.findByStatus(ProductStatus.PUBLISHED, categoryId, safePage, safeSize)
                .stream()
                .map(this::toProduct)
                .toList();
        return ProductPageResponse.of(items, safePage, safeSize, total);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductPageResponse searchPublished(String query, String categorySlug, Integer page, Integer size) {
        int safePage = safePage(page);
        int safeSize = safeSize(size);
        String needle = query == null ? "" : query.trim();
        List<ProductResponse> hits;
        if (searchIndex.available()) {
            var ids = searchIndex.search(needle, categorySlug);
            if (ids.isPresent()) {
                hits = new ArrayList<>();
                for (UUID productId : ids.get()) {
                    products.findProductById(productId)
                            .filter(product -> product.status() == ProductStatus.PUBLISHED)
                            .map(this::toProduct)
                            .ifPresent(hits::add);
                }
                return pageOf(hits, safePage, safeSize);
            }
        }
        hits = fallbackSearch(needle, categorySlug);
        return pageOf(hits, safePage, safeSize);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse publishedProduct(String slug) {
        Product product = products.findProductBySlug(Slug.from(slug))
                .filter(found -> found.status() == ProductStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Product " + slug + " was not found"));
        return toProduct(product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> publishedProductsByIds(Collection<UUID> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return List.of();
        }
        return products.findProductsByIds(Set.copyOf(productIds)).stream()
                .filter(product -> product.status() == ProductStatus.PUBLISHED)
                .map(this::toProduct)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> publishedProductNames() {
        return products.findPublishedNames();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductImage productImage(UUID imageId) {
        return productImages.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Product photo " + imageId + " was not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductImage productThumbnail(UUID imageId) {
        return productImages.findThumbnailById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Product photo " + imageId + " was not found"));
    }

    @Override
    @Transactional
    public int reindexPublished() {
        searchIndex.reset();
        int indexed = 0;
        for (Product product : products.findByStatus(ProductStatus.PUBLISHED, null)) {
            indexProduct(product);
            indexed++;
        }
        return indexed;
    }

    public void indexPublishedProduct(UUID productId) {
        products.findProductById(productId).ifPresent(product -> {
            if (product.status() == ProductStatus.PUBLISHED) {
                indexProduct(product);
            } else {
                searchIndex.delete(productId);
            }
        });
    }

    public void removeFromSearch(UUID productId) {
        searchIndex.delete(productId);
    }

    public void indexPublishedProductForVariant(UUID variantId) {
        products.findByVariantId(variantId).ifPresent(product -> {
            if (product.status() == ProductStatus.PUBLISHED) {
                indexProduct(product);
            }
        });
    }

    private List<ProductResponse> fallbackSearch(String needle, String categorySlug) {
        UUID categoryId = categoryId(categorySlug);
        if (categorySlug != null && !categorySlug.isBlank() && categoryId == null) {
            return List.of();
        }
        List<ProductResponse> published = products.findByStatus(ProductStatus.PUBLISHED, categoryId).stream()
                .map(this::toProduct)
                .toList();
        if (needle.isBlank()) {
            return published;
        }
        String lowered = needle.toLowerCase();
        return published.stream()
                .filter(product -> matches(product, lowered))
                .toList();
    }

    private boolean matches(ProductResponse product, String needle) {
        if (contains(product.name(), needle) || contains(product.description(), needle) || contains(product.slug(), needle)) {
            return true;
        }
        return product.variants().stream().anyMatch(variant ->
                contains(variant.sku(), needle) || contains(variant.label(), needle));
    }

    private static boolean contains(String value, String needle) {
        return value != null && value.toLowerCase().contains(needle);
    }

    private void indexProduct(Product product) {
        Category category = categories.findById(product.categoryId()).orElse(null);
        searchIndex.upsert(
                toProduct(product),
                category == null ? "" : category.name(),
                category == null ? "" : category.slug().value()
        );
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(CreateCategoryCommand command) {
        Category category = Category.create(UUID.randomUUID(), command.name(), clock.instant());
        if (categories.findBySlug(category.slug()).isPresent()) {
            throw new SlugAlreadyExistsException("category", category.slug());
        }
        categories.save(category);
        return toCategory(category, 0);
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
        if (product.status() == ProductStatus.PUBLISHED) {
            indexProduct(product);
        }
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
        outboxWriter.append(
                new ProductArchived(UUID.randomUUID(), now, product.id(), product.slug().value()),
                "Product",
                product.id().toString()
        );
        return toProduct(product);
    }

    @Override
    @Transactional
    public ProductResponse uploadImage(UUID productId, byte[] image) {
        Product product = requireProduct(productId);
        Instant now = clock.instant();
        ProductImage.upload(UUID.randomUUID(), product.id(), image);
        ProductPhotoProcessor.ProcessedPhoto processed = ProductPhotoProcessor.process(image);
        ProductImage stored = ProductImage.stored(
                UUID.randomUUID(),
                product.id(),
                processed.contentType(),
                processed.image(),
                processed.thumbnailContentType(),
                processed.thumbnail()
        );
        product.replaceImage(stored.publicPath(), now);
        productImages.replace(stored, now);
        products.save(product);
        if (product.status() == ProductStatus.PUBLISHED) {
            indexProduct(product);
        }
        return toProduct(product);
    }

    @Override
    @Transactional
    public ComboPack createComboDraft(String name, String sku, String packLabel, List<ComboCatalogueUseCase.ComboLineInput> items) {
        List<ComboCatalogueUseCase.ComboLineInput> requested = items == null ? List.of() : items;
        if (requested.size() < 2) {
            throw new InvalidCatalogueStateException("A combo needs at least two packs");
        }
        Set<UUID> seen = new HashSet<>();
        List<ComboPack.ComboLine> resolved = new ArrayList<>();
        for (ComboCatalogueUseCase.ComboLineInput item : requested) {
            if (item == null || item.variantId() == null) {
                throw new InvalidCatalogueStateException("Each combo item needs a pack");
            }
            if (!seen.add(item.variantId())) {
                throw new InvalidCatalogueStateException("A combo cannot include the same pack twice");
            }
            VariantSummary variant = findVariant(item.variantId())
                    .orElseThrow(() -> new ResourceNotFoundException("Pack " + item.variantId() + " was not found"));
            if (!variant.isPublished()) {
                throw new InvalidCatalogueStateException(variant.productName() + " must be published before it can go in a combo");
            }
            Product component = products.findProductById(variant.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product " + variant.productId() + " was not found"));
            Category category = categories.findById(component.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category " + component.categoryId() + " was not found"));
            if (isComboCategory(category)) {
                throw new InvalidCatalogueStateException("A combo cannot include another combo");
            }
            if (item.quantity() < 1) {
                throw new InvalidCatalogueStateException("Combo item quantity must be at least 1");
            }
            resolved.add(new ComboPack.ComboLine(
                    variant.variantId(),
                    variant.productId(),
                    variant.productName(),
                    variant.sku(),
                    variant.label(),
                    item.quantity()
            ));
        }

        UUID comboCategoryId = ensureCategory("Combo Deals").categoryId();
        String description = resolved.stream()
                .map(item -> item.quantity() + " × " + item.productName() + " (" + item.label() + ")")
                .collect(Collectors.joining(", ", "Includes ", "."));
        Product product = Product.draft(
                UUID.randomUUID(),
                comboCategoryId,
                name,
                description,
                null,
                clock.instant()
        );
        if (products.slugExists(product.slug())) {
            throw new SlugAlreadyExistsException("product", product.slug());
        }
        products.save(product);
        addVariantEntity(product.id(), sku, packLabel == null || packLabel.isBlank() ? "1 pack" : packLabel);
        Instant now = clock.instant();
        comboItems.saveAll(resolved.stream()
                .map(item -> new ComboItem(UUID.randomUUID(), product.id(), item.variantId(), item.quantity(), now))
                .toList());
        return toComboPack(requireProduct(product.id()));
    }

    @Override
    @Transactional
    public ComboPack publishCombo(UUID productId) {
        Product product = requireProduct(productId);
        Category category = categories.findById(product.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category " + product.categoryId() + " was not found"));
        if (!isComboCategory(category)) {
            throw new InvalidCatalogueStateException("Only a combo product can be published from the combo builder");
        }
        publish(productId);
        return toComboPack(requireProduct(productId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ComboPack> comboProducts() {
        Set<UUID> comboCategoryIds = categories.findAll().stream()
                .filter(this::isComboCategory)
                .map(Category::id)
                .collect(Collectors.toSet());
        return products.findAllProducts().stream()
                .filter(product -> comboCategoryIds.contains(product.categoryId()))
                .map(this::toComboPack)
                .toList();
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

    @Override
    @Transactional(readOnly = true)
    public List<ProductSummary> findProducts(Collection<UUID> productIds) {
        if (productIds.isEmpty()) {
            return List.of();
        }
        return products.findProductsByIds(Set.copyOf(productIds)).stream()
                .map(product -> new ProductSummary(
                        product.id(),
                        product.categoryId(),
                        product.name(),
                        product.slug().value(),
                        product.imageUrl(),
                        product.status().name(),
                        product.variants().stream().map(ProductVariant::id).toList()
                ))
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

    private CategoryResponse toCategory(Category category, long productCount) {
        return new CategoryResponse(category.id(), category.name(), category.slug().value(), productCount);
    }

    private UUID categoryId(String categorySlug) {
        if (categorySlug == null || categorySlug.isBlank()) {
            return null;
        }
        return categories.findBySlug(Slug.from(categorySlug)).map(Category::id).orElse(null);
    }

    private static int safePage(Integer page) {
        return page == null || page < 0 ? 0 : page;
    }

    private static int safeSize(Integer size) {
        if (size == null) {
            return 24;
        }
        return Math.clamp(size, 1, 48);
    }

    private static ProductPageResponse pageOf(List<ProductResponse> items, int page, int size) {
        int from = Math.min(page * size, items.size());
        int to = Math.min(from + size, items.size());
        return ProductPageResponse.of(items.subList(from, to), page, size, items.size());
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
                        .toList(),
                comboItems.findByComboProductId(product.id()).stream().map(this::toComboItem).toList()
        );
    }

    private ComboPack toComboPack(Product product) {
        ProductVariant variant = product.variants().isEmpty() ? null : product.variants().get(0);
        return new ComboPack(
                product.id(),
                product.categoryId(),
                product.name(),
                product.slug().value(),
                product.description(),
                product.status().name(),
                variant == null ? null : variant.id(),
                variant == null ? null : variant.sku().value(),
                variant == null ? null : variant.label(),
                comboItems.findByComboProductId(product.id()).stream()
                        .map(this::toComboItem)
                        .map(item -> new ComboPack.ComboLine(
                                item.variantId(),
                                item.productId(),
                                item.productName(),
                                item.sku(),
                                item.label(),
                                item.quantity()
                        ))
                        .toList()
        );
    }

    private ComboItemResponse toComboItem(ComboItem item) {
        VariantSummary variant = findVariant(item.componentVariantId())
                .orElseThrow(() -> new ResourceNotFoundException("Pack " + item.componentVariantId() + " was not found"));
        Product component = requireProduct(variant.productId());
        String categoryName = categories.findById(component.categoryId())
                .map(Category::name)
                .orElse(null);
        return new ComboItemResponse(
                variant.variantId(),
                variant.productId(),
                variant.productName(),
                variant.sku(),
                variant.label(),
                item.quantity(),
                variant.imageUrl(),
                categoryName
        );
    }

    private boolean isComboCategory(Category category) {
        String haystack = (category.name() + " " + category.slug().value()).toLowerCase(Locale.ROOT);
        return haystack.contains("combo");
    }
}
