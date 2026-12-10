package com.littleindiaexpress.reporting.application.dto;

public record DashboardResponse(
        long ordersPlacedToday,
        long ordersDeliveredToday,
        long salesTodayMinor,
        long openCodDueCount,
        long openCodDueMinor,
        long codPendingReconcileCount,
        long codPendingReconcileMinor,
        long codDiscrepancyCount,
        String currency
) {
}
