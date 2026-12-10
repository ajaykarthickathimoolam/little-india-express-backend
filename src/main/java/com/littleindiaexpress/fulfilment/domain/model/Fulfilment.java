package com.littleindiaexpress.fulfilment.domain.model;

import com.littleindiaexpress.fulfilment.domain.exception.InvalidFulfilmentStateException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Fulfilment {

    private final UUID id;
    private final UUID orderId;
    private final String orderNumber;
    private final Long version;
    private final Instant startedAt;
    private final List<FulfilmentLine> lines;
    private FulfilmentStatus status;
    private Instant updatedAt;
    private Instant readyAt;

    private Fulfilment(
            UUID id,
            UUID orderId,
            String orderNumber,
            FulfilmentStatus status,
            List<FulfilmentLine> lines,
            Long version,
            Instant startedAt,
            Instant updatedAt,
            Instant readyAt
    ) {
        this.id = id;
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.status = status;
        this.lines = new ArrayList<>(lines);
        this.version = version;
        this.startedAt = startedAt;
        this.updatedAt = updatedAt;
        this.readyAt = readyAt;
    }

    public static Fulfilment start(
            UUID id,
            UUID orderId,
            String orderNumber,
            List<FulfilmentLine> lines,
            Instant now
    ) {
        if (lines == null || lines.isEmpty()) {
            throw new InvalidFulfilmentStateException("A fulfilment needs at least one line to pick");
        }
        return new Fulfilment(id, orderId, orderNumber, FulfilmentStatus.STARTED, lines, null, now, now, null);
    }

    public static Fulfilment restore(
            UUID id,
            UUID orderId,
            String orderNumber,
            FulfilmentStatus status,
            List<FulfilmentLine> lines,
            Long version,
            Instant startedAt,
            Instant updatedAt,
            Instant readyAt
    ) {
        return new Fulfilment(id, orderId, orderNumber, status, lines, version, startedAt, updatedAt, readyAt);
    }

    public void markLinePicked(UUID variantId, Instant now) {
        assertOpen();
        boolean found = false;
        for (int i = 0; i < lines.size(); i++) {
            FulfilmentLine line = lines.get(i);
            if (line.variantId().equals(variantId)) {
                lines.set(i, line.markPicked());
                found = true;
                break;
            }
        }
        if (!found) {
            throw new InvalidFulfilmentStateException("That pack size is not on this fulfilment");
        }
        if (lines.stream().allMatch(FulfilmentLine::picked)) {
            status = FulfilmentStatus.PICKED;
        }
        updatedAt = now;
    }

    public void markAllPicked(Instant now) {
        assertOpen();
        for (int i = 0; i < lines.size(); i++) {
            lines.set(i, lines.get(i).markPicked());
        }
        status = FulfilmentStatus.PICKED;
        updatedAt = now;
    }

    public void pack(Instant now) {
        if (status == FulfilmentStatus.PACKED || status == FulfilmentStatus.READY_FOR_DISPATCH) {
            return;
        }
        if (status != FulfilmentStatus.PICKED && !lines.stream().allMatch(FulfilmentLine::picked)) {
            throw new InvalidFulfilmentStateException("Pick every line before packing");
        }
        status = FulfilmentStatus.PACKED;
        updatedAt = now;
    }

    public void readyForDispatch(Instant now) {
        if (status == FulfilmentStatus.READY_FOR_DISPATCH) {
            return;
        }
        if (status != FulfilmentStatus.PACKED) {
            throw new InvalidFulfilmentStateException("Pack the order before marking it ready for dispatch");
        }
        status = FulfilmentStatus.READY_FOR_DISPATCH;
        readyAt = now;
        updatedAt = now;
    }

    public void cancel(Instant now) {
        if (status == FulfilmentStatus.CANCELLED) {
            return;
        }
        if (status == FulfilmentStatus.READY_FOR_DISPATCH) {
            throw new InvalidFulfilmentStateException("This fulfilment is already ready for dispatch. Cancel from delivery if needed.");
        }
        status = FulfilmentStatus.CANCELLED;
        updatedAt = now;
    }

    private void assertOpen() {
        if (status == FulfilmentStatus.CANCELLED) {
            throw new InvalidFulfilmentStateException("This fulfilment was cancelled");
        }
        if (status == FulfilmentStatus.READY_FOR_DISPATCH) {
            throw new InvalidFulfilmentStateException("This fulfilment is already ready for dispatch");
        }
        if (status == FulfilmentStatus.PACKED) {
            throw new InvalidFulfilmentStateException("This fulfilment is already packed");
        }
    }

    public UUID id() {
        return id;
    }

    public UUID orderId() {
        return orderId;
    }

    public String orderNumber() {
        return orderNumber;
    }

    public FulfilmentStatus status() {
        return status;
    }

    public List<FulfilmentLine> lines() {
        return List.copyOf(lines);
    }

    public Long version() {
        return version;
    }

    public Instant startedAt() {
        return startedAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public Instant readyAt() {
        return readyAt;
    }
}
