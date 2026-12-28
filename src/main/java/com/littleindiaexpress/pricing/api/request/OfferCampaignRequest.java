package com.littleindiaexpress.pricing.api.request;

import com.littleindiaexpress.pricing.application.dto.OfferCampaignInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OfferCampaignRequest(
        @NotBlank @Size(max = 120) String title,
        @Size(max = 240) String subtitle,
        @NotNull Instant startsAt,
        @NotNull Instant endsAt,
        Boolean enabled,
        @NotEmpty @Size(max = 20) List<@Valid @NotNull Item> items
) {

    public record Item(
            @NotNull UUID productId,
            @NotBlank @Size(max = 120) String title,
            @Min(1) @Max(90) int discountPercent
    ) {
    }

    public OfferCampaignInput toInput() {
        return new OfferCampaignInput(
                title,
                subtitle,
                startsAt,
                endsAt,
                enabled == null || enabled,
                items.stream()
                        .map(item -> new OfferCampaignInput.Item(item.productId(), item.title(), item.discountPercent()))
                        .toList()
        );
    }
}
