package com.littleindiaexpress.pricing.application.port.in;

import java.util.UUID;

public interface SetPriceUseCase {

    PriceResponse setPrice(UUID variantId, long amountMinor, Long compareAtMinor);
}
