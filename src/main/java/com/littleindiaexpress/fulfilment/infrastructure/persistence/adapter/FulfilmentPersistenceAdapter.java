package com.littleindiaexpress.fulfilment.infrastructure.persistence.adapter;

import com.littleindiaexpress.fulfilment.application.port.out.FulfilmentRepository;
import com.littleindiaexpress.fulfilment.domain.model.Fulfilment;
import com.littleindiaexpress.fulfilment.domain.model.FulfilmentLine;
import com.littleindiaexpress.fulfilment.domain.model.FulfilmentStatus;
import com.littleindiaexpress.fulfilment.infrastructure.persistence.entity.FulfilmentEntity;
import com.littleindiaexpress.fulfilment.infrastructure.persistence.entity.FulfilmentLineEntity;
import com.littleindiaexpress.fulfilment.infrastructure.persistence.repository.FulfilmentJpaRepository;
import com.littleindiaexpress.fulfilment.infrastructure.persistence.repository.FulfilmentLineJpaRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class FulfilmentPersistenceAdapter implements FulfilmentRepository {

    private final FulfilmentJpaRepository fulfilments;
    private final FulfilmentLineJpaRepository lines;

    public FulfilmentPersistenceAdapter(FulfilmentJpaRepository fulfilments, FulfilmentLineJpaRepository lines) {
        this.fulfilments = fulfilments;
        this.lines = lines;
    }

    @Override
    public void insert(Fulfilment fulfilment) {
        fulfilments.save(toEntity(fulfilment));
        lines.saveAll(toLineEntities(fulfilment));
    }

    @Override
    public void update(Fulfilment fulfilment) {
        FulfilmentEntity entity = fulfilments.findById(fulfilment.id())
                .orElseThrow(() -> new IllegalStateException("Fulfilment " + fulfilment.id() + " disappeared"));
        if (!entity.getVersion().equals(fulfilment.version())) {
            throw new OptimisticLockingFailureException("Fulfilment " + fulfilment.id() + " was changed by someone else");
        }
        entity.apply(fulfilment.status(), fulfilment.updatedAt(), fulfilment.readyAt());
        fulfilments.flush();
        lines.deleteByFulfilmentId(fulfilment.id());
        lines.saveAll(toLineEntities(fulfilment));
    }

    @Override
    public Optional<Fulfilment> findById(UUID fulfilmentId) {
        return fulfilments.findById(fulfilmentId).map(entity -> withLines(List.of(entity)).get(0));
    }

    @Override
    public Optional<Fulfilment> findByOrderId(UUID orderId) {
        return fulfilments.findByOrderId(orderId).map(entity -> withLines(List.of(entity)).get(0));
    }

    @Override
    public List<Fulfilment> findRecent(FulfilmentStatus status, int limit) {
        List<FulfilmentEntity> entities = status == null
                ? fulfilments.findAllByOrderByUpdatedAtDesc(Limit.of(limit))
                : fulfilments.findByStatusOrderByUpdatedAtDesc(status, Limit.of(limit));
        return withLines(entities);
    }

    private List<Fulfilment> withLines(List<FulfilmentEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<FulfilmentLine>> byFulfilment = lines
                .findByFulfilmentIdInOrderByProductNameAsc(entities.stream().map(FulfilmentEntity::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(
                        FulfilmentLineEntity::getFulfilmentId,
                        Collectors.mapping(this::toDomain, Collectors.toList())
                ));
        return entities.stream()
                .map(entity -> toDomain(entity, byFulfilment.getOrDefault(entity.getId(), List.of())))
                .toList();
    }

    private FulfilmentEntity toEntity(Fulfilment fulfilment) {
        return new FulfilmentEntity(
                fulfilment.id(),
                fulfilment.orderId(),
                fulfilment.orderNumber(),
                fulfilment.status(),
                fulfilment.version(),
                fulfilment.startedAt(),
                fulfilment.updatedAt(),
                fulfilment.readyAt()
        );
    }

    private List<FulfilmentLineEntity> toLineEntities(Fulfilment fulfilment) {
        return fulfilment.lines().stream()
                .map(line -> new FulfilmentLineEntity(
                        line.id(),
                        fulfilment.id(),
                        line.variantId(),
                        line.sku(),
                        line.productName(),
                        line.variantLabel(),
                        line.quantity(),
                        line.picked()
                ))
                .toList();
    }

    private Fulfilment toDomain(FulfilmentEntity entity, List<FulfilmentLine> fulfilmentLines) {
        return Fulfilment.restore(
                entity.getId(),
                entity.getOrderId(),
                entity.getOrderNumber(),
                entity.getStatus(),
                fulfilmentLines,
                entity.getVersion(),
                entity.getStartedAt(),
                entity.getUpdatedAt(),
                entity.getReadyAt()
        );
    }

    private FulfilmentLine toDomain(FulfilmentLineEntity entity) {
        return new FulfilmentLine(
                entity.getId(),
                entity.getVariantId(),
                entity.getSku(),
                entity.getProductName(),
                entity.getVariantLabel(),
                entity.getQuantity(),
                entity.isPicked()
        );
    }
}
