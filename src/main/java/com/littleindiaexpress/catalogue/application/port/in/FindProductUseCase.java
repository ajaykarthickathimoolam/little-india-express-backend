package com.littleindiaexpress.catalogue.application.port.in;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface FindProductUseCase {

    List<ProductSummary> findProducts(Collection<UUID> productIds);
}
