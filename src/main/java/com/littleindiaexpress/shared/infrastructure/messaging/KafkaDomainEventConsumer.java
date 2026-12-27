package com.littleindiaexpress.shared.infrastructure.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import com.littleindiaexpress.shared.application.event.OutboxMessageHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Component
@ConditionalOnProperty(name = "lie.kafka.enabled", havingValue = "true")
public class KafkaDomainEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaDomainEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final List<OutboxMessageHandler> handlers;
    private final TransactionTemplate transactionTemplate;

    public KafkaDomainEventConsumer(
            ObjectMapper objectMapper,
            List<OutboxMessageHandler> handlers,
            TransactionTemplate transactionTemplate
    ) {
        this.objectMapper = objectMapper;
        this.handlers = handlers;
        this.transactionTemplate = transactionTemplate;
    }

    @KafkaListener(topics = "${lie.kafka.topic}", groupId = "${lie.kafka.group-id}")
    public void onEvent(String payload) {
        OutboxMessage message;
        try {
            message = objectMapper.readValue(payload, OutboxMessage.class);
        } catch (Exception exception) {
            log.warn("Skipping unreadable Kafka event: {}", exception.getMessage());
            return;
        }
        List<OutboxMessageHandler> matching = handlers.stream()
                .filter(handler -> handler.supports(message.eventType()))
                .toList();
        try {
            transactionTemplate.executeWithoutResult(status -> {
                for (OutboxMessageHandler handler : matching) {
                    handler.handle(message);
                }
            });
        } catch (RuntimeException exception) {
            log.warn("Kafka handler failed for {} {} — will retry", message.eventType(), message.id(), exception);
            throw exception;
        }
    }
}
