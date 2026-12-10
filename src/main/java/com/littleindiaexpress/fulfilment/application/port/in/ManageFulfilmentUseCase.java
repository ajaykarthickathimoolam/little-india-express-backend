package com.littleindiaexpress.fulfilment.application.port.in;

import com.littleindiaexpress.fulfilment.application.dto.FulfilmentResponse;
import com.littleindiaexpress.fulfilment.application.dto.FulfilmentSummaryResponse;

import java.util.List;
import java.util.UUID;

public interface ManageFulfilmentUseCase {

    FulfilmentResponse start(UUID orderId);

    List<FulfilmentSummaryResponse> list(String status, int limit);

    FulfilmentResponse get(UUID fulfilmentId);

    FulfilmentResponse pickLine(UUID fulfilmentId, UUID variantId);

    FulfilmentResponse pickAll(UUID fulfilmentId);

    FulfilmentResponse pack(UUID fulfilmentId);

    FulfilmentResponse readyForDispatch(UUID fulfilmentId);

    FulfilmentResponse cancel(UUID fulfilmentId);
}
