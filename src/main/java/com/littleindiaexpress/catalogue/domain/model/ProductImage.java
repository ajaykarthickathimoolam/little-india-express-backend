package com.littleindiaexpress.catalogue.domain.model;

import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;

import java.util.UUID;

public record ProductImage(
        UUID id,
        UUID productId,
        String contentType,
        byte[] image,
        String thumbnailContentType,
        byte[] thumbnail
) {

    public static final int MAX_BYTES = 5 * 1024 * 1024;

    public ProductImage {
        if (thumbnail == null || thumbnail.length == 0) {
            thumbnail = image;
            thumbnailContentType = contentType;
        }
        if (thumbnailContentType == null || thumbnailContentType.isBlank()) {
            thumbnailContentType = contentType;
        }
    }

    public static ProductImage upload(UUID id, UUID productId, byte[] image) {
        if (image == null || image.length == 0) {
            throw new InvalidCatalogueStateException("Upload a product photo");
        }
        if (image.length > MAX_BYTES) {
            throw new InvalidCatalogueStateException("Product photo must be 5 MB or smaller");
        }
        String contentType = detectType(image);
        return new ProductImage(id, productId, contentType, image, contentType, image);
    }

    public static ProductImage stored(
            UUID id,
            UUID productId,
            String contentType,
            byte[] image,
            String thumbnailContentType,
            byte[] thumbnail
    ) {
        return new ProductImage(id, productId, contentType, image, thumbnailContentType, thumbnail);
    }

    public String publicPath() {
        return "/api/v1/catalogue/images/" + id;
    }

    public String thumbnailPath() {
        return publicPath() + "/thumb";
    }

    public static String detectType(byte[] bytes) {
        if (startsWith(bytes, 0, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (startsWith(bytes, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "image/png";
        }
        if (startsWith(bytes, 0, 'R', 'I', 'F', 'F') && startsWith(bytes, 8, 'W', 'E', 'B', 'P')) {
            return "image/webp";
        }
        throw new InvalidCatalogueStateException("Product photo must be a JPEG, PNG or WebP image");
    }

    private static boolean startsWith(byte[] bytes, int offset, int... signature) {
        if (bytes.length < offset + signature.length) {
            return false;
        }
        for (int index = 0; index < signature.length; index++) {
            if ((bytes[offset + index] & 0xFF) != signature[index]) {
                return false;
            }
        }
        return true;
    }
}
