package com.littleindiaexpress.catalogue.application.port.out;

import com.littleindiaexpress.catalogue.domain.model.ProductImage;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ProductImageRepository {

    void replace(ProductImage image, Instant createdAt);

    Optional<ProductImage> findById(UUID imageId);

    Optional<ProductImage> findThumbnailById(UUID imageId);
}
