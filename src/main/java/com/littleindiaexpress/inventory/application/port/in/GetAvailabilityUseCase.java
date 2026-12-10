package com.littleindiaexpress.inventory.application.port.in;

import com.littleindiaexpress.inventory.application.dto.StockAvailabilityResponse;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface GetAvailabilityUseCase {

    StockAvailabilityResponse availability(UUID variantId);

    List<StockAvailabilityResponse> availabilityFor(Collection<UUID> variantIds);
}
