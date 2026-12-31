package com.littleindiaexpress.catalogue.application.dto;

import java.util.List;

public record ProductPageResponse(
        List<ProductResponse> items,
        int page,
        int size,
        long total,
        int totalPages
) {

    public static ProductPageResponse of(List<ProductResponse> items, int page, int size, long total) {
        int totalPages = size <= 0 ? 0 : (int) Math.ceil(total / (double) size);
        return new ProductPageResponse(items, page, size, total, Math.max(totalPages, total == 0 ? 0 : 1));
    }
}
