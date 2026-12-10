package com.littleindiaexpress.fulfilment.application.port.out;

import com.littleindiaexpress.fulfilment.domain.model.Fulfilment;
import com.littleindiaexpress.fulfilment.domain.model.FulfilmentStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FulfilmentRepository {

    void insert(Fulfilment fulfilment);

    void update(Fulfilment fulfilment);

    Optional<Fulfilment> findById(UUID fulfilmentId);

    Optional<Fulfilment> findByOrderId(UUID orderId);

    List<Fulfilment> findRecent(FulfilmentStatus status, int limit);
}
