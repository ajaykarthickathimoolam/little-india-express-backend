package com.littleindiaexpress.notification.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.customer.application.port.in.CustomerContact;
import com.littleindiaexpress.customer.application.port.in.FindCustomerContactUseCase;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
            "DeliveryDispatched",
            "DeliveryCompleted",
            "DeliveryFailed"
    );

    private final NotificationRepository notifications;
    private final NotificationChannel channel;
    private final FindCustomerContactUseCase customers;
    private final FindOrderUseCase orders;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public NotificationApplicationService(
            NotificationRepository notifications,
            NotificationChannel channel,
            FindCustomerContactUseCase customers,
            FindOrderUseCase orders,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.notifications = notifications;
        this.channel = channel;
        this.customers = customers;
        this.orders = orders;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public boolean supports(String eventType) {
        return SUPPORTED.contains(eventType);
    }

    @Override
    @Transactional
    public void process(OutboxMessage message) {
        if (!supports(message.eventType())) {
            return;
        }
        Optional<Notification> existing = notifications.findBySourceEventId(message.id());
        if (existing.isPresent() && existing.get().alreadySent()) {
            return;
        }
        Optional<NotificationTemplate> template = notifications.findActiveTemplateByEventType(message.eventType());
        if (template.isEmpty()) {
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
        if (contact == null || contact.email() == null || contact.email().isBlank()) {
            log.warn("Skipping {} — no recipient email for order {}", message.eventType(), orderNumber);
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

        Notification notification = existing.orElseGet(() -> Notification.draft(
                message.id(),
                message.eventType(),
                template.get(),
                contact.email(),
                TemplateRenderer.subject(template.get(), variables),
                TemplateRenderer.body(template.get(), variables),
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
                    exception.getMessage() == null ? "send failed" : exception.getMessage(),
                    clock.instant()
            );
            notifications.update(notification);
            notifications.insertAttempt(notification.id(), attempt);
            throw exception;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> listRecent(int limit) {
        return notifications.findRecent(limit).stream().map(this::toResponse).toList();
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
                notification.orderId(),
                notification.orderNumber(),
                notification.createdAt(),
                notification.updatedAt()
        );
    }
}
