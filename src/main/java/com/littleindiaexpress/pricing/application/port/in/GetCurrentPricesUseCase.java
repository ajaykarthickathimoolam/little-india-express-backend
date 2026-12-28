package com.littleindiaexpress.pricing.application.port.in;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface GetCurrentPricesUseCase {

    List<PriceResponse> currentPrices(Collection<UUID> variantIds);

    /** Regular prices without any live offer applied. */
    List<PriceResponse> basePrices(Collection<UUID> variantIds);
}
