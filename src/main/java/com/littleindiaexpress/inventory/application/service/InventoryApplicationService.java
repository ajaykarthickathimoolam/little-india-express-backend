package com.littleindiaexpress.inventory.application.service;

import com.littleindiaexpress.inventory.application.command.ReceiveStockCommand;
import com.littleindiaexpress.inventory.application.command.ReserveStockCommand;
import com.littleindiaexpress.inventory.application.dto.ReservationResponse;
import com.littleindiaexpress.inventory.application.dto.StockAvailabilityResponse;
import com.littleindiaexpress.inventory.application.port.in.ExpireReservationsUseCase;
import com.littleindiaexpress.inventory.application.port.in.GetAvailabilityUseCase;
import com.littleindiaexpress.inventory.application.port.in.ManageReservationUseCase;
import com.littleindiaexpress.inventory.application.port.in.EnsureStockUseCase;
import com.littleindiaexpress.inventory.application.port.in.ReceiveStockUseCase;
import com.littleindiaexpress.inventory.application.port.in.ReserveStockUseCase;
import com.littleindiaexpress.inventory.application.port.in.StockLevelsUseCase;
import com.littleindiaexpress.inventory.application.port.out.InventoryRepository;
import com.littleindiaexpress.inventory.application.port.out.MovementRepository;
import com.littleindiaexpress.inventory.application.port.out.ReservationRepository;
import com.littleindiaexpress.inventory.domain.event.StockConsumed;
import com.littleindiaexpress.inventory.domain.event.StockReleased;
import com.littleindiaexpress.inventory.domain.exception.InsufficientStockException;
import com.littleindiaexpress.inventory.domain.exception.InvalidInventoryStateException;
import com.littleindiaexpress.inventory.domain.model.InventoryItem;
import com.littleindiaexpress.inventory.domain.model.InventoryItemId;
import com.littleindiaexpress.inventory.domain.model.InventoryMovement;
import com.littleindiaexpress.inventory.domain.model.MovementId;
import com.littleindiaexpress.inventory.domain.model.Quantity;
import com.littleindiaexpress.inventory.domain.model.ReservationDraft;
import com.littleindiaexpress.inventory.domain.model.ReservationId;
import com.littleindiaexpress.inventory.domain.model.ReservationStatus;
import com.littleindiaexpress.inventory.domain.model.StockReservation;
import com.littleindiaexpress.inventory.domain.model.VariantId;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class InventoryApplicationService implements ReceiveStockUseCase, GetAvailabilityUseCase, ReserveStockUseCase,
        ManageReservationUseCase, ExpireReservationsUseCase, StockLevelsUseCase, EnsureStockUseCase {

    private static final Duration RESERVATION_TTL = Duration.ofMinutes(30);

    private final InventoryRepository inventoryRepository;
    private final ReservationRepository reservationRepository;
    private final MovementRepository movementRepository;
    private final OutboxWriter outboxWriter;
    private final Clock clock;
    private final TransactionTemplate transactionTemplate;

    public InventoryApplicationService(
            InventoryRepository inventoryRepository,
            ReservationRepository reservationRepository,
            MovementRepository movementRepository,
            OutboxWriter outboxWriter,
            Clock clock,
            TransactionTemplate transactionTemplate
    ) {
        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
        this.movementRepository = movementRepository;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    @Transactional
    public StockAvailabilityResponse receive(ReceiveStockCommand command) {
        VariantId variantId = new VariantId(command.variantId());
        Quantity received = Quantity.of(command.onHandQuantity());
        Quantity safety = Quantity.of(command.safetyStockQuantity());
        return inventoryRepository.findByVariantId(variantId)
                .map(existing -> addToExisting(existing, received, safety))
                .orElseGet(() -> receiveNew(variantId, received, safety));
    }

    @Override
    @Transactional
    public void ensureStock(UUID variantIdValue, int onHandQuantity, int safetyStockQuantity) {
        VariantId variantId = new VariantId(variantIdValue);
        if (inventoryRepository.findByVariantId(variantId).isPresent()) {
            return;
        }
        receiveNew(variantId, Quantity.of(onHandQuantity), Quantity.of(safetyStockQuantity));
    }

    private StockAvailabilityResponse receiveNew(VariantId variantId, Quantity onHandQuantity, Quantity safetyStockQuantity) {
        Instant now = clock.instant();
        InventoryItem item = InventoryItem.receive(
                new InventoryItemId(UUID.randomUUID()),
                variantId,
                onHandQuantity,
                safetyStockQuantity
        );
        inventoryRepository.save(item, now);
        movementRepository.save(InventoryMovement.receipt(
                new MovementId(UUID.randomUUID()),
                item.id(),
                variantId,
                item.onHand(),
                now
        ));
        return toAvailability(item);
    }

    private StockAvailabilityResponse addToExisting(InventoryItem existing, Quantity received, Quantity safetyStock) {
        Instant now = clock.instant();
        if (!inventoryRepository.addOnHand(existing.variantId(), received, safetyStock, now)) {
            throw new InvalidInventoryStateException(
                    "Cannot receive " + received.value() + " for variant " + existing.variantId().value()
                            + " without going below reserved or safety stock");
        }
        movementRepository.save(InventoryMovement.adjustment(
                new MovementId(UUID.randomUUID()),
                existing.id(),
                existing.variantId(),
                received,
                "Stock receipt",
                now
        ));
        return toAvailability(requireItem(existing.variantId()));
    }

    @Override
    @Transactional(readOnly = true)
    public StockAvailabilityResponse availability(UUID variantId) {
        return toAvailability(requireItem(new VariantId(variantId)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockAvailabilityResponse> availabilityFor(Collection<UUID> variantIds) {
        if (variantIds.isEmpty()) {
            return List.of();
        }
        return inventoryRepository.findByVariantIds(variantIds).stream().map(this::toAvailability).toList();
    }

    @Override
    public ReservationResponse reserve(ReserveStockCommand command) {
        return reservationRepository.findByIdempotencyKey(command.idempotencyKey())
                .map(this::toExistingReservation)
                .orElseGet(() -> reserveNew(command));
    }

    private ReservationResponse reserveNew(ReserveStockCommand command) {
        try {
            return transactionTemplate.execute(status -> reserveInTransaction(command));
        } catch (DataIntegrityViolationException exception) {
            return reservationRepository.findByIdempotencyKey(command.idempotencyKey())
                    .map(this::toExistingReservation)
                    .orElseThrow(() -> exception);
        }
    }

    private ReservationResponse reserveInTransaction(ReserveStockCommand command) {
        VariantId variantId = new VariantId(command.variantId());
        InventoryItem item = requireItem(variantId);
        Instant now = clock.instant();
        ReservationDraft draft = item.planReservation(
                Quantity.of(command.quantity()),
                command.idempotencyKey(),
                now,
                now.plus(RESERVATION_TTL)
        );
        boolean reserved = inventoryRepository.reserveIfAvailable(variantId, Quantity.of(command.quantity()), now);
        if (!reserved) {
            throw new InsufficientStockException(variantId, Quantity.of(command.quantity()), item.available());
        }
        reservationRepository.save(draft.reservation());
        movementRepository.save(draft.movement());
        outboxWriter.append(draft.event(), "InventoryItem", item.id().value().toString());
        InventoryItem updated = requireItem(variantId);
        StockReservation reservation = draft.reservation();
        return new ReservationResponse(
                reservation.id().value(),
                variantId.value(),
                reservation.quantity().value(),
                updated.available().value(),
                reservation.status().name()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Integer> availableQuantities(Collection<UUID> variantIds) {
        if (variantIds.isEmpty()) {
            return Map.of();
        }
        return inventoryRepository.findByVariantIds(variantIds).stream()
                .collect(Collectors.toMap(item -> item.variantId().value(), item -> item.available().value()));
    }

    @Override
    @Transactional
    public UUID holdForOrder(UUID variantId, int quantity, String idempotencyKey) {
        ReservationResponse reservation = reserve(new ReserveStockCommand(variantId, quantity, idempotencyKey));
        commit(reservation.reservationId());
        return reservation.reservationId();
    }

    private void commit(UUID reservationId) {
        StockReservation reservation = requireReservation(reservationId);
        reservation.assertCommittable();
        if (reservation.status() == ReservationStatus.COMMITTED) {
            return;
        }
        boolean committed = reservationRepository.transition(
                reservation.id(), EnumSet.of(ReservationStatus.ACTIVE), ReservationStatus.COMMITTED, clock.instant());
        if (!committed) {
            requireReservation(reservationId).assertCommittable();
        }
    }

    @Override
    @Transactional
    public void release(UUID reservationId, String reason) {
        StockReservation reservation = requireReservation(reservationId);
        if (!reservation.status().isHeld()) {
            return;
        }
        endHold(reservation, ReservationStatus.HELD, ReservationStatus.RELEASED, reason);
    }

    @Override
    @Transactional
    public void consume(UUID reservationId, String reason) {
        StockReservation reservation = requireReservation(reservationId);
        if (reservation.status() == ReservationStatus.CONSUMED) {
            return;
        }
        if (reservation.status() != ReservationStatus.COMMITTED) {
            throw new InvalidInventoryStateException(
                    "Reservation " + reservationId + " is " + reservation.status().name().toLowerCase()
                            + " and cannot be consumed");
        }
        Instant now = clock.instant();
        boolean transitioned = reservationRepository.transition(
                reservation.id(),
                EnumSet.of(ReservationStatus.COMMITTED),
                ReservationStatus.CONSUMED,
                now
        );
        if (!transitioned) {
            StockReservation latest = requireReservation(reservationId);
            if (latest.status() == ReservationStatus.CONSUMED) {
                return;
            }
            throw new InvalidInventoryStateException(
                    "Reservation " + reservationId + " could not be consumed from status " + latest.status());
        }
        if (!inventoryRepository.consumeReserved(reservation.variantId(), reservation.quantity(), now)) {
            throw new IllegalStateException("Could not consume reserved stock for variant "
                    + reservation.variantId().value() + " reservation " + reservationId);
        }
        movementRepository.save(InventoryMovement.sale(new MovementId(UUID.randomUUID()), reservation, reason, now));
        outboxWriter.append(
                StockConsumed.of(reservation, reason, now),
                "InventoryItem",
                reservation.stockItemId().value().toString()
        );
    }

    @Override
    public int expireDue(int limit) {
        int expired = 0;
        for (StockReservation reservation : reservationRepository.findActiveExpiredBefore(clock.instant(), limit)) {
            Boolean ended = transactionTemplate.execute(status -> endHold(
                    reservation, EnumSet.of(ReservationStatus.ACTIVE), ReservationStatus.EXPIRED, "Hold expired"));
            if (Boolean.TRUE.equals(ended)) {
                expired++;
            }
        }
        return expired;
    }

    private boolean endHold(
            StockReservation reservation,
            Set<ReservationStatus> from,
            ReservationStatus outcome,
            String reason
    ) {
        Instant now = clock.instant();
        if (!reservationRepository.transition(reservation.id(), from, outcome, now)) {
            return false;
        }
        if (!inventoryRepository.releaseReserved(reservation.variantId(), reservation.quantity(), now)) {
            throw new IllegalStateException("Reserved stock for variant " + reservation.variantId().value()
                    + " is lower than reservation " + reservation.id().value());
        }
        movementRepository.save(InventoryMovement.release(new MovementId(UUID.randomUUID()), reservation, reason, now));
        outboxWriter.append(
                StockReleased.of(reservation, outcome, reason, now),
                "InventoryItem",
                reservation.stockItemId().value().toString()
        );
        return true;
    }

    private StockReservation requireReservation(UUID reservationId) {
        return reservationRepository.findById(new ReservationId(reservationId))
                .orElseThrow(() -> new ResourceNotFoundException("Reservation " + reservationId + " was not found"));
    }

    private ReservationResponse toExistingReservation(StockReservation reservation) {
        InventoryItem item = requireItem(reservation.variantId());
        return new ReservationResponse(
                reservation.id().value(),
                reservation.variantId().value(),
                reservation.quantity().value(),
                item.available().value(),
                reservation.status().name()
        );
    }

    private InventoryItem requireItem(VariantId variantId) {
        return inventoryRepository.findByVariantId(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("No stock item for variant " + variantId.value()));
    }

    private StockAvailabilityResponse toAvailability(InventoryItem item) {
        return new StockAvailabilityResponse(
                item.id().value(),
                item.variantId().value(),
                item.onHand().value(),
                item.reserved().value(),
                item.safetyStock().value(),
                item.available().value()
        );
    }
}
