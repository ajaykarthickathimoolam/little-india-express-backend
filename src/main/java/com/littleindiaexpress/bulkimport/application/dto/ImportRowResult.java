package com.littleindiaexpress.bulkimport.application.dto;

public record ImportRowResult(
        int rowNumber,
        String sku,
        String productName,
        String status,
        String message
) {
}
