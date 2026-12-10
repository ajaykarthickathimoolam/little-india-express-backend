package com.littleindiaexpress.pricing.application.port.out;

import com.littleindiaexpress.pricing.domain.model.VariantPrice;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PriceRepository {

    Optional<UUID> findPriceListId(String code);

    Optional<VariantPrice> findOpenPrice(UUID priceListId, UUID variantId);

    List<VariantPrice> findOpenPrices(UUID priceListId, Collection<UUID> variantIds);

    void close(VariantPrice closed);

    void insert(VariantPrice opened);
}
