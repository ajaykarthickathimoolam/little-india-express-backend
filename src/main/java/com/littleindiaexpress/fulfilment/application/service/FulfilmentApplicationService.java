package com.littleindiaexpress.fulfilment.application.service;

import com.littleindiaexpress.fulfilment.application.dto.FulfilmentResponse;
import com.littleindiaexpress.fulfilment.application.dto.FulfilmentSummaryResponse;
import com.littleindiaexpress.fulfilment.application.port.in.FindFulfilmentUseCase;
import com.littleindiaexpress.fulfilment.application.port.in.FulfilmentSnapshot;
import com.littleindiaexpress.fulfilment.application.port.in.ManageFulfilmentUseCase;
import com.littleindiaexpress.fulfilment.application.port.out.FulfilmentRepository;
import com.littleindiaexpress.fulfilment.domain.event.FulfilmentStarted;
import com.littleindiaexpress.fulfilment.domain.event.OrderPacked;
import com.littleindiaexpress.fulfilment.domain.event.ReadyForDispatch;
import com.littleindiaexpress.fulfilment.domain.exception.InvalidFulfilmentStateException;
import com.littleindiaexpress.fulfilment.domain.model.Fulfilment;
import com.littleindiaexpress.fulfilment.domain.model.FulfilmentLine;
import com.littleindiaexpress.fulfilment.domain.model.FulfilmentStatus;
import com.littleindiaexpress.ordering.application.port.in.FindOrderUseCase;
import com.littleindiaexpress.ordering.application.port.in.OrderSnapshot;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class FulfilmentApplicationService implements ManageFulfilmentUseCase, FindFulfilmentUseCase {

    private final FulfilmentRepository fulfilments;
    private final FindOrderUseCase orders;
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    public FulfilmentApplicationService(
            FulfilmentRepository fulfilments,
            FindOrderUseCase orders,
            OutboxWriter outboxWriter,
            Clock clock
    ) {
        this.fulfilments = fulfilments;
        this.orders = orders;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    @Override
    @Transactional
    public FulfilmentResponse start(UUID orderId) {
        Optional<Fulfilment> existing = fulfilments.findByOrderId(orderId);
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }
        OrderSnapshot order = orders.findOrder(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order " + orderId + " was not found"));
        if (!order.isConfirmed()) {
            throw new InvalidFulfilmentStateException(
                    "Confirm order " + order.orderNumber() + " before starting pick and pack");
        }
        Fulfilment fulfilment = Fulfilment.start(
                UUID.randomUUID(),
                order.orderId(),
                order.orderNumber(),
                order.lines().stream()
                        .map(line -> new FulfilmentLine(
                                UUID.randomUUID(),
                                line.variantId(),
                                line.sku(),
                                line.productName(),
                                line.variantLabel(),
                                line.quantity(),
                                false
                        ))
                        .toList(),
                clock.instant()
        );
        fulfilments.insert(fulfilment);
        outboxWriter.append(FulfilmentStarted.of(fulfilment), "Fulfilment", fulfilment.id().toString());
        return toResponse(fulfilment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FulfilmentSummaryResponse> list(String status, int limit) {
        return fulfilments.findRecent(parseStatus(status), limit).stream().map(this::toSummary).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FulfilmentResponse get(UUID fulfilmentId) {
        return toResponse(require(fulfilmentId));
    }

    @Override
    @Transactional
    public FulfilmentResponse pickLine(UUID fulfilmentId, UUID variantId) {
        Fulfilment fulfilment = require(fulfilmentId);
        assertOrderStillConfirmed(fulfilment);
        fulfilment.markLinePicked(variantId, clock.instant());
        fulfilments.update(fulfilment);
        return toResponse(fulfilment);
    }

    @Override
    @Transactional
    public FulfilmentResponse pickAll(UUID fulfilmentId) {
        Fulfilment fulfilment = require(fulfilmentId);
        assertOrderStillConfirmed(fulfilment);
        fulfilment.markAllPicked(clock.instant());
        fulfilments.update(fulfilment);
        return toResponse(fulfilment);
    }

    @Override
    @Transactional
    public FulfilmentResponse pack(UUID fulfilmentId) {
        Fulfilment fulfilment = require(fulfilmentId);
        assertOrderStillConfirmed(fulfilment);
        fulfilment.pack(clock.instant());
        fulfilments.update(fulfilment);
        outboxWriter.append(OrderPacked.of(fulfilment, clock.instant()), "Fulfilment", fulfilment.id().toString());
        return toResponse(fulfilment);
    }

    @Override
    @Transactional
    public FulfilmentResponse readyForDispatch(UUID fulfilmentId) {
        Fulfilment fulfilment = require(fulfilmentId);
        assertOrderStillConfirmed(fulfilment);
        fulfilment.readyForDispatch(clock.instant());
        fulfilments.update(fulfilment);
        outboxWriter.append(ReadyForDispatch.of(fulfilment), "Fulfilment", fulfilment.id().toString());
        return toResponse(fulfilment);
    }

    @Override
    @Transactional
    public FulfilmentResponse cancel(UUID fulfilmentId) {
        Fulfilment fulfilment = require(fulfilmentId);
        fulfilment.cancel(clock.instant());
        fulfilments.update(fulfilment);
        return toResponse(fulfilment);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FulfilmentSnapshot> findById(UUID fulfilmentId) {
        return fulfilments.findById(fulfilmentId).map(this::toSnapshot);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FulfilmentSnapshot> findByOrderId(UUID orderId) {
        return fulfilments.findByOrderId(orderId).map(this::toSnapshot);
    }

    private void assertOrderStillConfirmed(Fulfilment fulfilment) {
        OrderSnapshot order = orders.findOrder(fulfilment.orderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order " + fulfilment.orderId() + " was not found"));
        if (order.isCancelled()) {
            throw new InvalidFulfilmentStateException("Order " + order.orderNumber() + " was cancelled");
        }
        if (!order.isConfirmed()) {
            throw new InvalidFulfilmentStateException("Order " + order.orderNumber() + " is not confirmed");
        }
    }

    private Fulfilment require(UUID fulfilmentId) {
        return fulfilments.findById(fulfilmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Fulfilment " + fulfilmentId + " was not found"));
    }

    private static FulfilmentStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return FulfilmentStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BusinessException("INVALID_STATUS_FILTER", "Unknown fulfilment status " + status);
        }
    }

    private FulfilmentSnapshot toSnapshot(Fulfilment fulfilment) {
        return new FulfilmentSnapshot(
                fulfilment.id(),
                fulfilment.orderId(),
                fulfilment.orderNumber(),
                fulfilment.status().name()
        );
    }

    private FulfilmentSummaryResponse toSummary(Fulfilment fulfilment) {
        int picked = (int) fulfilment.lines().stream().filter(FulfilmentLine::picked).count();
        return new FulfilmentSummaryResponse(
                fulfilment.id(),
                fulfilment.orderId(),
                fulfilment.orderNumber(),
                fulfilment.status().name(),
                fulfilment.updatedAt(),
                fulfilment.lines().size(),
                picked
        );
    }

    private FulfilmentResponse toResponse(Fulfilment fulfilment) {
        return new FulfilmentResponse(
                fulfilment.id(),
                fulfilment.orderId(),
                fulfilment.orderNumber(),
                fulfilment.status().name(),
                fulfilment.startedAt(),
                fulfilment.updatedAt(),
                fulfilment.readyAt(),
                fulfilment.lines().stream()
                        .map(line -> new FulfilmentResponse.Line(
                                line.variantId(),
                                line.sku(),
                                line.productName(),
                                line.variantLabel(),
                                line.quantity(),
                                line.picked()
                        ))
                        .toList()
        );
    }
}
