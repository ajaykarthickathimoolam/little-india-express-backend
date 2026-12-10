package com.littleindiaexpress.inventory.application.port.out;

import com.littleindiaexpress.inventory.domain.model.ReservationId;
import com.littleindiaexpress.inventory.domain.model.ReservationStatus;
import com.littleindiaexpress.inventory.domain.model.StockReservation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ReservationRepository {

    Optional<StockReservation> findByIdempotencyKey(String idempotencyKey);

    Optional<StockReservation> findById(ReservationId id);

    List<StockReservation> findActiveExpiredBefore(Instant now, int limit);

    void save(StockReservation reservation);

    /** Moves the reservation only if it is still in one of {@code from}, so two callers cannot both win. */
    boolean transition(ReservationId id, Set<ReservationStatus> from, ReservationStatus to, Instant at);
}
