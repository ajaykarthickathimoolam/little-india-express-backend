package com.littleindiaexpress.catalogue.api.controller;

import com.littleindiaexpress.catalogue.api.request.AddVariantRequest;
import com.littleindiaexpress.catalogue.api.request.CreateCategoryRequest;
import com.littleindiaexpress.catalogue.api.request.CreateProductRequest;
import com.littleindiaexpress.catalogue.application.command.AddVariantCommand;
import com.littleindiaexpress.catalogue.application.command.CreateCategoryCommand;
import com.littleindiaexpress.catalogue.application.command.CreateProductCommand;
import com.littleindiaexpress.catalogue.application.dto.CategoryResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductResponse;
import com.littleindiaexpress.catalogue.application.port.in.ManageCatalogueUseCase;
import com.littleindiaexpress.catalogue.application.port.in.SearchIndexUseCase;
import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/catalogue")
public class AdminCatalogueController {

    private final ManageCatalogueUseCase catalogue;
    private final SearchIndexUseCase searchIndex;

    public AdminCatalogueController(ManageCatalogueUseCase catalogue, SearchIndexUseCase searchIndex) {
        this.catalogue = catalogue;
        this.searchIndex = searchIndex;
    }

    @PostMapping("/reindex")
    public java.util.Map<String, Integer> reindex() {
        return java.util.Map.of("indexed", searchIndex.reindexPublished());
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        return catalogue.createCategory(new CreateCategoryCommand(request.name()));
    }

    @GetMapping("/products")
    public List<ProductResponse> products() {
        return catalogue.allProducts();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody CreateProductRequest request) {
        return catalogue.createProduct(new CreateProductCommand(
                request.categoryId(),
                request.name(),
                request.description(),
                request.imageUrl()
        ));
    }

    @PostMapping("/products/{productId}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse addVariant(@PathVariable UUID productId, @Valid @RequestBody AddVariantRequest request) {
        return catalogue.addVariant(productId, new AddVariantCommand(request.sku(), request.label()));
    }

    @PostMapping("/products/{productId}/publish")
    public ProductResponse publish(@PathVariable UUID productId) {
        return catalogue.publish(productId);
    }

    @PostMapping("/products/{productId}/archive")
    public ProductResponse archive(@PathVariable UUID productId) {
        return catalogue.archive(productId);
    }

    @PostMapping(path = "/products/{productId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductResponse uploadImage(@PathVariable UUID productId, @RequestPart("image") MultipartFile image) {
        return catalogue.uploadImage(productId, bytes(image));
    }

    private static byte[] bytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidCatalogueStateException("Upload a product photo");
        }
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new InvalidCatalogueStateException("Product photo could not be read");
        }
    }
}
