package com.littleindiaexpress.identity.application.port.in;

import java.util.List;
import java.util.UUID;

public interface FindDeliveryDriversUseCase {

    List<DeliveryDriverSummary> listDrivers();

    DeliveryDriverSummary requireDriver(UUID userId);
}
