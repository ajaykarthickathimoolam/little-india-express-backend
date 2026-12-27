package com.littleindiaexpress.notification.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.customer.application.port.in.CustomerContact;
import com.littleindiaexpress.customer.application.port.in.FindCustomerContactUseCase;
import com.littleindiaexpress.notification.application.dto.NotificationChannelStatus;
import com.littleindiaexpress.notification.application.dto.NotificationResponse;
import com.littleindiaexpress.notification.application.port.in.ListNotificationsUseCase;
import com.littleindiaexpress.notification.application.port.in.ProcessOutboxNotificationUseCase;
import com.littleindiaexpress.notification.application.port.out.NotificationChannel;
import com.littleindiaexpress.notification.application.port.out.NotificationRepository;
import com.littleindiaexpress.notification.domain.model.Notification;
import com.littleindiaexpress.notification.domain.model.NotificationAttempt;
import com.littleindiaexpress.notification.domain.model.NotificationTemplate;
import com.littleindiaexpress.notification.domain.policy.TemplateRenderer;
import com.littleindiaexpress.ordering.application.port.in.FindOrderUseCase;
import com.littleindiaexpress.ordering.application.port.in.OrderSnapshot;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class NotificationApplicationService implements ProcessOutboxNotificationUseCase, ListNotificationsUseCase {

    private static final Logger log = LoggerFactory.getLogger(NotificationApplicationService.class);
    private static final Set<String> SUPPORTED = Set.of(
            "OrderPlaced",
            "OrderConfirmed",
            "OrderCancelled",
            "DeliveryDispatched",
            "DeliveryCompleted",
            "DeliveryFailed"
    );

    private final NotificationRepository notifications;
    private final List<NotificationChannel> channels;
    private final FindCustomerContactUseCase customers;
    private final FindOrderUseCase orders;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final TransactionTemplate perNotificationTx;
    private final boolean mailEnabled;
    private final String mailProvider;
    private final boolean smsEnabled;
    private final String smsProvider;

    public NotificationApplicationService(
            NotificationRepository notifications,
            List<NotificationChannel> channels,
            FindCustomerContactUseCase customers,
            FindOrderUseCase orders,
            ObjectMapper objectMapper,
            Clock clock,
            PlatformTransactionManager transactionManager,
            @Value("${lie.mail.enabled:false}") boolean mailEnabled,
            @Value("${lie.mail.provider:smtp}") String mailProvider,
            @Value("${lie.sms.enabled:false}") boolean smsEnabled,
            @Value("${lie.sms.provider:twilio}") String smsProvider
    ) {
        this.notifications = notifications;
        this.channels = channels;
        this.customers = customers;
        this.orders = orders;
        this.objectMapper = objectMapper;
        this.clock = clock;
        // Own transaction per message: a later rollback must not forget that a customer was already messaged.
        this.perNotificationTx = new TransactionTemplate(transactionManager);
        this.perNotificationTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.mailEnabled = mailEnabled;
        this.mailProvider = mailProvider;
        this.smsEnabled = smsEnabled;
        this.smsProvider = smsProvider;
    }

    public boolean supports(String eventType) {
        return SUPPORTED.contains(eventType);
    }

    @Override
    public void process(OutboxMessage message) {
        if (!supports(message.eventType())) {
            return;
        }
        List<NotificationTemplate> templates = notifications.findActiveTemplatesByEventType(message.eventType());
        if (templates.isEmpty()) {
            log.debug("No active notification template for {}", message.eventType());
            return;
        }

        JsonNode payload = readPayload(message.payload());
        UUID orderId = textUuid(payload, "orderId");
        String orderNumber = text(payload, "orderNumber");
        UUID customerId = textUuid(payload, "customerId");
        if (customerId == null && orderId != null) {
            customerId = orders.findOrder(orderId).map(OrderSnapshot::customerId).orElse(null);
        }
        CustomerContact contact = customerId == null
                ? null
                : customers.findByCustomerId(customerId).orElse(null);
        if (contact == null) {
            log.warn("Skipping {} — no customer contact for order {}", message.eventType(), orderNumber);
            return;
        }

        Long totalMinor = payload.hasNonNull("totalMinor") ? payload.get("totalMinor").asLong() : null;
        String currency = text(payload, "currency");
        String driverName = text(payload, "driverName");
        Map<String, String> variables = TemplateRenderer.variables(
                contact.fullName(),
                orderNumber,
                totalMinor,
                currency,
                driverName
        );

        RuntimeException failure = null;
        for (NotificationTemplate template : templates) {
            String recipient = recipientFor(template.channel(), contact);
            if (recipient == null) {
                log.warn("Skipping {} {} — no {} recipient for order {}", message.eventType(), template.channel(), template.channel(), orderNumber);
                continue;
            }
            try {
                perNotificationTx.executeWithoutResult(status ->
                        deliver(message, template, recipient, variables, orderId, orderNumber));
            } catch (RuntimeException exception) {
                failure = exception;
            }
        }
        if (failure != null) {
            throw failure;
        }
    }

    private void deliver(
            OutboxMessage message,
            NotificationTemplate template,
            String recipient,
            Map<String, String> variables,
            UUID orderId,
            String orderNumber
    ) {
        Optional<Notification> existing = notifications.findBySourceEventIdAndChannel(message.id(), template.channel());
        if (existing.isPresent() && existing.get().alreadySent()) {
            return;
        }
        NotificationChannel channel = channels.stream()
                .filter(candidate -> candidate.supports(template.channel()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No sender for channel " + template.channel()));

        Notification notification = existing.orElseGet(() -> Notification.draft(
                message.id(),
                message.eventType(),
                template,
                recipient,
                TemplateRenderer.subject(template, variables),
                TemplateRenderer.body(template, variables),
                orderId,
                orderNumber,
                clock.instant()
        ));
        if (existing.isEmpty()) {
            notifications.insert(notification);
        }

        try {
            String detail = channel.send(notification);
            NotificationAttempt attempt = notification.markSent(detail, clock.instant());
            notifications.update(notification);
            notifications.insertAttempt(notification.id(), attempt);
        } catch (RuntimeException exception) {
            NotificationAttempt attempt = notification.markFailed(
                    truncate(exception.getMessage() == null ? "send failed" : exception.getMessage()),
                    clock.instant()
            );
            notifications.update(notification);
            notifications.insertAttempt(notification.id(), attempt);
            // Rethrowing would roll back and replay the whole event, including messages that did go out.
            log.warn("{} {} for order {} was not sent: {}",
                    message.eventType(), template.channel(), orderNumber, exception.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> listRecent(int limit) {
        return notifications.findRecent(limit).stream().map(this::toResponse).toList();
    }

    public NotificationChannelStatus channelStatus() {
        return new NotificationChannelStatus(
                mailEnabled,
                mailEnabled ? mailProvider : "log",
                smsEnabled,
                smsEnabled ? smsProvider : "log"
        );
    }

    private static String recipientFor(String channel, CustomerContact contact) {
        if ("SMS".equals(channel)) {
            return blankToNull(contact.phone());
        }
        return blankToNull(contact.email());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String truncate(String detail) {
        return detail.length() <= 512 ? detail : detail.substring(0, 512);
    }

    private JsonNode readPayload(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (Exception exception) {
            throw new IllegalStateException("Invalid outbox payload", exception);
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static UUID textUuid(JsonNode node, String field) {
        String value = text(node, field);
        if (value == null || value.isBlank()) {
            return null;
        }
        return UUID.fromString(value);
    }

    private NotificationResponse toResponse(Notification notification) {
        NotificationAttempt attempt = notification.latestAttempt();
        return new NotificationResponse(
                notification.id(),
                notification.sourceEventId(),
                notification.eventType(),
                notification.templateCode(),
                notification.channel(),
                notification.recipient(),
                notification.subject(),
                notification.body(),
                notification.status().name(),
                attempt == null ? null : attempt.detail(),
                notification.orderId(),
                notification.orderNumber(),
                notification.createdAt(),
                notification.updatedAt()
        );
    }
}
