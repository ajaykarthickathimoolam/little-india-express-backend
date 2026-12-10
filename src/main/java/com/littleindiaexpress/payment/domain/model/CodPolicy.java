package com.littleindiaexpress.payment.domain.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record CodPolicy(
        UUID id,
        String code,
        long maxOrderMinor,
        Set<String> allowedRegions,
        String currency,
        boolean active
) {

    public static CodPolicy of(
            UUID id,
            String code,
            long maxOrderMinor,
            String allowedRegionsCsv,
            String currency,
            boolean active
    ) {
        Set<String> regions = Arrays.stream(allowedRegionsCsv.split(","))
                .map(String::trim)
                .filter(part -> !part.isEmpty())
                .map(part -> part.toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
        return new CodPolicy(id, code, maxOrderMinor, regions, currency, active);
    }

    public boolean allowsRegion(String region) {
        if (allowedRegions.contains("*")) {
            return true;
        }
        if (region == null || region.isBlank()) {
            return false;
        }
        return allowedRegions.contains(region.trim().toUpperCase(Locale.ROOT));
    }
}
