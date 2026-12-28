package com.littleindiaexpress.pricing.application.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OfferCampaignInput(
        String title,
        String subtitle,
        Instant startsAt,
        Instant endsAt,
        boolean enabled,
        List<Item> items
) {

    public record Item(UUID productId, String title, int discountPercent) {
    }
}
