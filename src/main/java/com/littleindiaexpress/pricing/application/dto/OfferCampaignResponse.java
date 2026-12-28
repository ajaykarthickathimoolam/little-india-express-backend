package com.littleindiaexpress.pricing.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OfferCampaignResponse(
        UUID campaignId,
        String title,
        String subtitle,
        Instant startsAt,
        Instant endsAt,
        boolean enabled,
        String status,
        UUID bannerId,
        List<Item> items
) {

    public record Item(
            UUID productId,
            UUID categoryId,
            String productName,
            String slug,
            String imageUrl,
            String productStatus,
            String title,
            int discountPercent,
            UUID variantId,
            Long regularMinor,
            Long offerMinor
    ) {
    }
}
