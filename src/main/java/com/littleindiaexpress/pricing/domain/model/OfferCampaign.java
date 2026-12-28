package com.littleindiaexpress.pricing.domain.model;

import com.littleindiaexpress.pricing.domain.exception.InvalidOfferException;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record OfferCampaign(
        UUID id,
        String title,
        String subtitle,
        Instant startsAt,
        Instant endsAt,
        boolean enabled,
        UUID bannerId,
        List<OfferItem> items,
        Instant createdAt,
        Instant updatedAt
) {

    public static final int MAX_ITEMS = 20;

    public OfferCampaign {
        if (title == null || title.isBlank()) {
            throw new InvalidOfferException("Offer title is required");
        }
        title = title.trim();
        subtitle = subtitle == null || subtitle.isBlank() ? null : subtitle.trim();
        if (startsAt == null || endsAt == null) {
            throw new InvalidOfferException("Choose when the offer starts and expires");
        }
        if (!endsAt.isAfter(startsAt)) {
            throw new InvalidOfferException("Expiry must be after the start date");
        }
        if (items == null || items.isEmpty()) {
            throw new InvalidOfferException("Add at least one product to the offer");
        }
        if (items.size() > MAX_ITEMS) {
            throw new InvalidOfferException("An offer can include at most " + MAX_ITEMS + " products");
        }
        Set<UUID> seen = new HashSet<>();
        for (OfferItem item : items) {
            if (!seen.add(item.productId())) {
                throw new InvalidOfferException("Each product can be added to an offer only once");
            }
        }
        items = List.copyOf(items);
    }

    public boolean isLiveAt(Instant now) {
        return enabled && !now.isBefore(startsAt) && now.isBefore(endsAt);
    }

    public boolean overlaps(OfferCampaign other) {
        return startsAt.isBefore(other.endsAt) && other.startsAt.isBefore(endsAt);
    }

    public Status statusAt(Instant now) {
        if (!now.isBefore(endsAt)) {
            return Status.EXPIRED;
        }
        if (!enabled) {
            return Status.DISABLED;
        }
        return now.isBefore(startsAt) ? Status.SCHEDULED : Status.LIVE;
    }

    public OfferCampaign withEnabled(boolean next, Instant now) {
        return new OfferCampaign(id, title, subtitle, startsAt, endsAt, next, bannerId, items, createdAt, now);
    }

    public enum Status {
        SCHEDULED,
        LIVE,
        EXPIRED,
        DISABLED
    }
}
