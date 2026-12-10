package com.littleindiaexpress.catalogue.application.port.in;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FindVariantUseCase {

    Optional<VariantSummary> findVariant(UUID variantId);

    List<VariantSummary> findVariants(Collection<UUID> variantIds);
}
