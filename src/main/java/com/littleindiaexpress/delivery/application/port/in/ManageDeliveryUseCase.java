package com.littleindiaexpress.delivery.application.port.in;

import com.littleindiaexpress.delivery.application.dto.DeliveryResponse;
import com.littleindiaexpress.delivery.application.dto.DeliverySummaryResponse;
import com.littleindiaexpress.delivery.application.dto.OtpStatusResponse;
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

    /**
     * Completes delivery. Always requires the 6-digit customer OTP.
     * For COD, {@code cashCollected} must be true (driver received cash).
     */
    DeliveryResponse complete(UUID deliveryId, String otp, boolean cashCollected, UUID collectedBy);

    DeliveryResponse resendCodOtp(UUID deliveryId);

    /**
     * Replaces the current code and returns the new one without sending it, for when messages do not reach the
     * customer. The store passes it to the customer directly, so callers must limit this to store admins.
     */
    DeliveryResponse issueOtpForStore(UUID deliveryId, UUID issuedBy);

    OtpStatusResponse otpStatus(UUID deliveryId);

    DeliveryResponse fail(UUID deliveryId, String reason);
}
