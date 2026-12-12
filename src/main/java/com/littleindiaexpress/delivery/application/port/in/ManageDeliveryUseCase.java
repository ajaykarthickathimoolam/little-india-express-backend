package com.littleindiaexpress.delivery.application.port.in;

import com.littleindiaexpress.delivery.application.dto.DeliveryResponse;
import com.littleindiaexpress.delivery.application.dto.DeliverySummaryResponse;
import com.littleindiaexpress.identity.application.port.in.DeliveryDriverSummary;

import java.util.List;
import java.util.UUID;

public interface ManageDeliveryUseCase {

    /** Opens a delivery for a fulfilment that is ready for dispatch. Repeating returns the existing one. */
    DeliveryResponse createFromFulfilment(UUID fulfilmentId);

    List<DeliverySummaryResponse> list(String status, UUID driverUserId, int limit);

    List<DeliveryDriverSummary> listDrivers();

    DeliveryResponse get(UUID deliveryId);

    DeliveryResponse assign(UUID deliveryId, UUID driverUserId);

    DeliveryResponse dispatch(UUID deliveryId);

    /** Completes delivery. For COD, otp must be the 6-digit customer code. */
    DeliveryResponse complete(UUID deliveryId, String otp);

    DeliveryResponse resendCodOtp(UUID deliveryId);

    DeliveryResponse fail(UUID deliveryId, String reason);
}
