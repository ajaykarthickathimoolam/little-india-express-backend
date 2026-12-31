package com.littleindiaexpress.catalogue.api.controller;

import com.littleindiaexpress.catalogue.application.dto.CategoryResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductPageResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductResponse;
import com.littleindiaexpress.catalogue.application.port.in.BrowseCatalogueUseCase;
import com.littleindiaexpress.catalogue.domain.model.ProductImage;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalogue")
public class CatalogueController {

    private final BrowseCatalogueUseCase catalogue;

    public CatalogueController(BrowseCatalogueUseCase catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return catalogue.categories();
    }

    @GetMapping("/products")
    public ProductPageResponse products(
            @RequestParam(name = "category", required = false) String categorySlug,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "size", required = false) Integer size
    ) {
        return catalogue.publishedProducts(categorySlug, page, size);
    }

    @GetMapping("/products/slug/{slug}")
    public ProductResponse product(@PathVariable String slug) {
        return catalogue.publishedProduct(slug);
    }

    @GetMapping("/products/lookup")
    public List<ProductResponse> lookup(@RequestParam(name = "productIds", required = false) String productIds) {
        return catalogue.publishedProductsByIds(parseIds(productIds));
    }

    @GetMapping("/product-names")
    public List<String> productNames() {
        return catalogue.publishedProductNames();
    }

    @GetMapping("/search")
    public ProductPageResponse search(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "category", required = false) String categorySlug,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "size", required = false) Integer size
    ) {
        return catalogue.searchPublished(query, categorySlug, page, size);
    }

    @GetMapping("/images/{imageId}")
    public ResponseEntity<byte[]> image(@PathVariable UUID imageId) {
        return imageResponse(catalogue.productImage(imageId));
    }

    @GetMapping("/images/{imageId}/thumb")
    public ResponseEntity<byte[]> thumbnail(@PathVariable UUID imageId) {
        return imageResponse(catalogue.productThumbnail(imageId));
    }

    private static ResponseEntity<byte[]> imageResponse(ProductImage image) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable())
                .header("X-Content-Type-Options", "nosniff")
                .body(image.image());
    }

    private static List<UUID> parseIds(String productIds) {
        if (productIds == null || productIds.isBlank()) {
            return List.of();
        }
        return Arrays.stream(productIds.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(UUID::fromString)
                .toList();
    }
}
