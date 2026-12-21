package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.event.OutboxMessage;
import com.littleindiaexpress.shared.application.event.OutboxMessageHandler;
import com.littleindiaexpress.shared.application.event.OutboxReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Component
public class OutboxPoller {

    private static final Logger log = LoggerFactory.getLogger(OutboxPoller.class);
    private static final int BATCH_SIZE = 50;

    private final OutboxReader outbox;
    private final List<OutboxMessageHandler> handlers;
    private final TransactionTemplate transactionTemplate;
    private final ObjectProvider<KafkaOutboxPublisher> kafkaPublisher;

    public OutboxPoller(
            OutboxReader outbox,
            List<OutboxMessageHandler> handlers,
            TransactionTemplate transactionTemplate,
            ObjectProvider<KafkaOutboxPublisher> kafkaPublisher
    ) {
        this.outbox = outbox;
        this.handlers = handlers;
        this.transactionTemplate = transactionTemplate;
        this.kafkaPublisher = kafkaPublisher;
    }

    @Scheduled(
            initialDelayString = "${lie.outbox.poll-delay:PT5S}",
            fixedDelayString = "${lie.outbox.poll-delay:PT5S}"
    )
    public void poll() {
        List<OutboxMessage> batch = outbox.claimUnpublished(BATCH_SIZE);
        for (OutboxMessage message : batch) {
            try {
                transactionTemplate.executeWithoutResult(status -> process(message));
            } catch (RuntimeException exception) {
                log.warn(
                        "Outbox handler failed for {} {} — will retry",
                        message.eventType(),
                        message.id(),
                        exception
                );
            }
        }
    }

    void process(OutboxMessage message) {
        KafkaOutboxPublisher publisher = kafkaPublisher.getIfAvailable();
        if (publisher != null) {
            publisher.publish(message);
            outbox.markPublished(message.id());
            return;
        }
        List<OutboxMessageHandler> matching = handlers.stream()
                .filter(handler -> handler.supports(message.eventType()))
                .toList();
        if (matching.isEmpty()) {
            outbox.markPublished(message.id());
            return;
        }
        for (OutboxMessageHandler handler : matching) {
            handler.handle(message);
        }
        outbox.markPublished(message.id());
    }
}
