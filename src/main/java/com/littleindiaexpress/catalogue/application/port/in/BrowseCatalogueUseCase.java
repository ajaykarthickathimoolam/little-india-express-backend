package com.littleindiaexpress.catalogue.application.port.in;

import com.littleindiaexpress.catalogue.application.dto.CategoryResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductPageResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductResponse;
import com.littleindiaexpress.catalogue.domain.model.ProductImage;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface BrowseCatalogueUseCase {

    List<CategoryResponse> categories();

    ProductPageResponse publishedProducts(String categorySlug, Integer page, Integer size);

    ProductPageResponse searchPublished(String query, String categorySlug, Integer page, Integer size);

    ProductResponse publishedProduct(String slug);

    List<ProductResponse> publishedProductsByIds(Collection<UUID> productIds);

    List<String> publishedProductNames();

    ProductImage productImage(UUID imageId);

    ProductImage productThumbnail(UUID imageId);
}
