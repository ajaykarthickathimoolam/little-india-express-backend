package com.littleindiaexpress.catalogue.api.controller;

import com.littleindiaexpress.catalogue.application.dto.CategoryResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductResponse;
import com.littleindiaexpress.catalogue.application.port.in.BrowseCatalogueUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
    public List<ProductResponse> products(@RequestParam(name = "category", required = false) String categorySlug) {
        return catalogue.publishedProducts(categorySlug);
    }

    @GetMapping("/search")
    public List<ProductResponse> search(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "category", required = false) String categorySlug
    ) {
        return catalogue.searchPublished(query, categorySlug);
    }
}
