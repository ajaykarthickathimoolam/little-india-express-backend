package com.littleindiaexpress.catalogue.application.port.in;

import com.littleindiaexpress.catalogue.application.dto.CategoryResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductResponse;

import java.util.List;

public interface BrowseCatalogueUseCase {

    List<CategoryResponse> categories();

    List<ProductResponse> publishedProducts(String categorySlug);

    List<ProductResponse> searchPublished(String query, String categorySlug);
}
