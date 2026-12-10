package com.littleindiaexpress.payment.infrastructure.persistence.adapter;

import com.littleindiaexpress.payment.application.port.out.PaymentRepository;
import com.littleindiaexpress.payment.domain.model.CashHandover;
import com.littleindiaexpress.payment.domain.model.CodCollection;
import com.littleindiaexpress.payment.domain.model.CodPolicy;
import com.littleindiaexpress.payment.domain.model.CodReconciliation;
import com.littleindiaexpress.payment.domain.model.Payment;
import com.littleindiaexpress.payment.domain.model.PaymentAttempt;
import com.littleindiaexpress.payment.domain.model.PaymentStatus;
import com.littleindiaexpress.payment.infrastructure.persistence.entity.CashHandoverEntity;
import com.littleindiaexpress.payment.infrastructure.persistence.entity.CodCollectionEntity;
import com.littleindiaexpress.payment.infrastructure.persistence.entity.CodPolicyEntity;
import com.littleindiaexpress.payment.infrastructure.persistence.entity.CodReconciliationEntity;
import com.littleindiaexpress.payment.infrastructure.persistence.entity.PaymentAttemptEntity;
import com.littleindiaexpress.payment.infrastructure.persistence.entity.PaymentEntity;
import com.littleindiaexpress.payment.infrastructure.persistence.repository.CashHandoverJpaRepository;
import com.littleindiaexpress.payment.infrastructure.persistence.repository.CodCollectionJpaRepository;
import com.littleindiaexpress.payment.infrastructure.persistence.repository.CodPolicyJpaRepository;
import com.littleindiaexpress.payment.infrastructure.persistence.repository.CodReconciliationJpaRepository;
import com.littleindiaexpress.payment.infrastructure.persistence.repository.PaymentAttemptJpaRepository;
import com.littleindiaexpress.payment.infrastructure.persistence.repository.PaymentJpaRepository;
import com.littleindiaexpress.shared.kernel.domain.Money;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class PaymentPersistenceAdapter implements PaymentRepository {

    private final PaymentJpaRepository payments;
    private final CodPolicyJpaRepository policies;
    private final PaymentAttemptJpaRepository attempts;
    private final CodCollectionJpaRepository collections;
    private final CashHandoverJpaRepository handovers;
    private final CodReconciliationJpaRepository reconciliations;

    public PaymentPersistenceAdapter(
            PaymentJpaRepository payments,
            CodPolicyJpaRepository policies,
            PaymentAttemptJpaRepository attempts,
            CodCollectionJpaRepository collections,
            CashHandoverJpaRepository handovers,
            CodReconciliationJpaRepository reconciliations
    ) {
        this.payments = payments;
        this.policies = policies;
        this.attempts = attempts;
        this.collections = collections;
        this.handovers = handovers;
        this.reconciliations = reconciliations;
    }

    @Override
    public Optional<CodPolicy> findActivePolicy(String code) {
        return policies.findByCodeAndActiveTrue(code).map(this::toDomain);
    }

    @Override
    public void insert(Payment payment) {
        payments.save(toEntity(payment));
    }

    @Override
    public void update(Payment payment) {
        PaymentEntity entity = payments.findById(payment.id())
                .orElseThrow(() -> new IllegalStateException("Payment " + payment.id() + " disappeared"));
        if (!entity.getVersion().equals(payment.version())) {
            throw new OptimisticLockingFailureException("Payment " + payment.id() + " was changed by someone else");
        }
        entity.apply(
                payment.status(),
                payment.amountCollected() == null ? null : payment.amountCollected().amountMinor(),
                payment.updatedAt()
        );
        payments.flush();
    }

    @Override
    public void insertAttempt(UUID paymentId, PaymentAttempt attempt) {
        attempts.save(new PaymentAttemptEntity(
                attempt.id(),
                paymentId,
                attempt.provider(),
                attempt.outcome(),
                attempt.providerRef(),
                attempt.attemptedAt()
        ));
    }

    @Override
    public void insertCollection(UUID paymentId, CodCollection collection) {
        collections.save(new CodCollectionEntity(
                collection.id(),
                paymentId,
                collection.deliveryId(),
                collection.amount().amountMinor(),
                collection.amount().currency(),
                collection.collectedBy(),
                collection.collectedAt()
        ));
    }

    @Override
    public void insertHandover(UUID paymentId, CashHandover handover) {
        handovers.save(new CashHandoverEntity(
                handover.id(),
                paymentId,
                handover.amount().amountMinor(),
                handover.amount().currency(),
                handover.handedOverBy(),
                handover.receivedBy(),
                handover.handedOverAt()
        ));
    }

    @Override
    public void insertReconciliation(UUID paymentId, CodReconciliation reconciliation) {
        reconciliations.save(new CodReconciliationEntity(
                reconciliation.id(),
                paymentId,
                reconciliation.expected().amountMinor(),
                reconciliation.actual().amountMinor(),
                reconciliation.expected().currency(),
                reconciliation.outcome(),
                reconciliation.note(),
                reconciliation.reconciledBy(),
                reconciliation.reconciledAt()
        ));
    }

    @Override
    public Optional<Payment> findById(UUID paymentId) {
        return payments.findById(paymentId).map(entity -> withRelated(List.of(entity)).get(0));
    }

    @Override
    public Optional<Payment> findByOrderId(UUID orderId) {
        return payments.findByOrderId(orderId).map(entity -> withRelated(List.of(entity)).get(0));
    }

    @Override
    public List<Payment> findRecent(PaymentStatus status, int limit) {
        List<PaymentEntity> entities = status == null
                ? payments.findAllByOrderByUpdatedAtDesc(Limit.of(limit))
                : payments.findByStatusOrderByUpdatedAtDesc(status, Limit.of(limit));
        return withRelated(entities);
    }

    private List<Payment> withRelated(List<PaymentEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = entities.stream().map(PaymentEntity::getId).toList();
        Map<UUID, PaymentAttempt> latestAttempts = attempts.findByPaymentIdIn(ids).stream()
                .collect(Collectors.groupingBy(PaymentAttemptEntity::getPaymentId))
                .entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().stream()
                                .max((a, b) -> a.getAttemptedAt().compareTo(b.getAttemptedAt()))
                                .map(this::toDomain)
                                .orElse(null)
                ));
        Map<UUID, CodCollection> collectionByPayment = collections.findByPaymentIdIn(ids).stream()
                .collect(Collectors.toMap(CodCollectionEntity::getPaymentId, this::toDomain));
        Map<UUID, CashHandover> handoverByPayment = handovers.findByPaymentIdIn(ids).stream()
                .collect(Collectors.toMap(CashHandoverEntity::getPaymentId, this::toDomain));
        Map<UUID, CodReconciliation> reconciliationByPayment = reconciliations.findByPaymentIdIn(ids).stream()
                .collect(Collectors.toMap(CodReconciliationEntity::getPaymentId, this::toDomain));
        return entities.stream()
                .map(entity -> toDomain(
                        entity,
                        latestAttempts.get(entity.getId()),
                        collectionByPayment.get(entity.getId()),
                        handoverByPayment.get(entity.getId()),
                        reconciliationByPayment.get(entity.getId())
                ))
                .toList();
    }

    private PaymentEntity toEntity(Payment payment) {
        return new PaymentEntity(
                payment.id(),
                payment.orderId(),
                payment.orderNumber(),
                payment.method(),
                payment.status(),
                payment.amountDue().amountMinor(),
                payment.amountCollected() == null ? null : payment.amountCollected().amountMinor(),
                payment.amountDue().currency(),
                payment.region(),
                payment.createdAt(),
                payment.updatedAt()
        );
    }

    private CodPolicy toDomain(CodPolicyEntity entity) {
        return CodPolicy.of(
                entity.getId(),
                entity.getCode(),
                entity.getMaxOrderMinor(),
                entity.getAllowedRegions(),
                entity.getCurrency(),
                entity.isActive()
        );
    }

    private Payment toDomain(
            PaymentEntity entity,
            PaymentAttempt attempt,
            CodCollection collection,
            CashHandover handover,
            CodReconciliation reconciliation
    ) {
        return Payment.restore(
                entity.getId(),
                entity.getOrderId(),
                entity.getOrderNumber(),
                entity.getMethod(),
                entity.getStatus(),
                new Money(entity.getAmountDueMinor(), entity.getCurrency()),
                entity.getAmountCollectedMinor() == null
                        ? null
                        : new Money(entity.getAmountCollectedMinor(), entity.getCurrency()),
                entity.getRegion(),
                entity.getVersion(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                collection,
                handover,
                reconciliation,
                attempt
        );
    }

    private PaymentAttempt toDomain(PaymentAttemptEntity entity) {
        return new PaymentAttempt(
                entity.getId(),
                entity.getProvider(),
                entity.getOutcome(),
                entity.getProviderRef(),
                entity.getAttemptedAt()
        );
    }

    private CodCollection toDomain(CodCollectionEntity entity) {
        return new CodCollection(
                entity.getId(),
                entity.getDeliveryId(),
                new Money(entity.getAmountMinor(), entity.getCurrency()),
                entity.getCollectedBy(),
                entity.getCollectedAt()
        );
    }

    private CashHandover toDomain(CashHandoverEntity entity) {
        return new CashHandover(
                entity.getId(),
                new Money(entity.getAmountMinor(), entity.getCurrency()),
                entity.getHandedOverBy(),
                entity.getReceivedBy(),
                entity.getHandedOverAt()
        );
    }

    private CodReconciliation toDomain(CodReconciliationEntity entity) {
        return new CodReconciliation(
                entity.getId(),
                new Money(entity.getExpectedMinor(), entity.getCurrency()),
                new Money(entity.getActualMinor(), entity.getCurrency()),
                entity.getOutcome(),
                entity.getNote(),
                entity.getReconciledBy(),
                entity.getReconciledAt()
        );
    }
}
