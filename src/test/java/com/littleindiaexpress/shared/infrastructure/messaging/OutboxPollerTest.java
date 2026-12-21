package com.littleindiaexpress.shared.infrastructure.messaging;

import com.littleindiaexpress.shared.application.event.OutboxMessage;
import com.littleindiaexpress.shared.application.event.OutboxMessageHandler;
import com.littleindiaexpress.shared.application.event.OutboxReader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxPollerTest {

    @Test
    void whenKafkaOffHandlersRunInProcess() {
        RecordingOutbox outbox = new RecordingOutbox();
        AtomicInteger handled = new AtomicInteger();
        OutboxMessageHandler handler = new OutboxMessageHandler() {
            @Override
            public boolean supports(String eventType) {
                return true;
            }

            @Override
            public void handle(OutboxMessage message) {
                handled.incrementAndGet();
            }
        };

        OutboxPoller poller = new OutboxPoller(outbox, List.of(handler), null, emptyPublisher());
        OutboxMessage message = sample();
        poller.process(message);

        assertThat(handled.get()).isEqualTo(1);
        assertThat(outbox.published).containsExactly(message.id());
    }

    @Test
    void whenKafkaOnPublishesAndSkipsInProcessHandlers() {
        RecordingOutbox outbox = new RecordingOutbox();
        AtomicInteger handled = new AtomicInteger();
        OutboxMessageHandler handler = new OutboxMessageHandler() {
            @Override
            public boolean supports(String eventType) {
                return true;
            }

            @Override
            public void handle(OutboxMessage message) {
                handled.incrementAndGet();
            }
        };
        RecordingPublisher publisher = new RecordingPublisher();

        OutboxPoller poller = new OutboxPoller(outbox, List.of(handler), null, publisherProvider(publisher));
        OutboxMessage message = sample();
        poller.process(message);

        assertThat(publisher.published).containsExactly(message);
        assertThat(handled.get()).isZero();
        assertThat(outbox.published).containsExactly(message.id());
    }

    private static OutboxMessage sample() {
        return new OutboxMessage(
                UUID.randomUUID(),
                "Product",
                UUID.randomUUID().toString(),
                "ProductPublished",
                "{}",
                Instant.parse("2026-12-19T08:00:00Z")
        );
    }

    private static ObjectProvider<KafkaOutboxPublisher> emptyPublisher() {
        return publisherProvider(null);
    }

    private static ObjectProvider<KafkaOutboxPublisher> publisherProvider(KafkaOutboxPublisher publisher) {
        return new ObjectProvider<>() {
            @Override
            public KafkaOutboxPublisher getObject() {
                return publisher;
            }

            @Override
            public KafkaOutboxPublisher getIfAvailable() {
                return publisher;
            }

            @Override
            public KafkaOutboxPublisher getIfUnique() {
                return publisher;
            }

            @Override
            public Stream<KafkaOutboxPublisher> stream() {
                return publisher == null ? Stream.empty() : Stream.of(publisher);
            }
        };
    }

    private static final class RecordingOutbox implements OutboxReader {
        private final List<UUID> published = new ArrayList<>();

        @Override
        public List<OutboxMessage> claimUnpublished(int limit) {
            return List.of();
        }

        @Override
        public void markPublished(UUID eventId) {
            published.add(eventId);
        }
    }

    private static final class RecordingPublisher extends KafkaOutboxPublisher {
        private final List<OutboxMessage> published = new ArrayList<>();

        private RecordingPublisher() {
            super(null, null, "lie.domain-events");
        }

        @Override
        public void publish(OutboxMessage message) {
            published.add(message);
        }
    }
}
