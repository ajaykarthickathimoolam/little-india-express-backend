package com.littleindiaexpress.pricing.domain.model;

import com.littleindiaexpress.pricing.domain.exception.InvalidOfferException;

import java.util.UUID;

public record OfferBanner(UUID id, String contentType, byte[] image) {

    public static final int MAX_BYTES = 5 * 1024 * 1024;

    public static OfferBanner upload(UUID id, byte[] image) {
        if (image == null || image.length == 0) {
            throw new InvalidOfferException("Upload a banner image");
        }
        if (image.length > MAX_BYTES) {
            throw new InvalidOfferException("Banner image must be 5 MB or smaller");
        }
        return new OfferBanner(id, detectType(image), image);
    }

    static String detectType(byte[] bytes) {
        if (startsWith(bytes, 0, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (startsWith(bytes, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "image/png";
        }
        if (startsWith(bytes, 0, 'R', 'I', 'F', 'F') && startsWith(bytes, 8, 'W', 'E', 'B', 'P')) {
            return "image/webp";
        }
        throw new InvalidOfferException("Banner must be a JPEG, PNG or WebP image");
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
