package com.littleindiaexpress.reporting.application.dto;

import java.time.LocalDate;

public record DailySalesResponse(
        LocalDate day,
        long orderCount,
        long salesMinor,
        String currency
) {
}
