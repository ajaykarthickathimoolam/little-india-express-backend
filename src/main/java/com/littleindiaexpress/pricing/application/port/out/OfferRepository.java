package com.littleindiaexpress.pricing.application.port.out;

import com.littleindiaexpress.pricing.domain.model.OfferBanner;
import com.littleindiaexpress.pricing.domain.model.OfferCampaign;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface OfferRepository {

    List<OfferCampaign> findAll();

    List<OfferCampaign> findLive(Instant now);

    /** Discount percent by product for every campaign live at {@code now}. */
    Map<UUID, Integer> findLiveDiscounts(Instant now);

    Optional<OfferCampaign> findById(UUID id);

    /** Serialises campaign writes so overlapping offers cannot be saved at the same time. */
    void lockForWrite();

    void save(OfferCampaign campaign, OfferBanner newBanner);

    void delete(UUID id);

    Optional<OfferBanner> findBanner(UUID bannerId);
}
