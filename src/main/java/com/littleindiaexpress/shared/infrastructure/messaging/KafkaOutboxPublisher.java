package com.littleindiaexpress.shared.infrastructure.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnProperty(name = "lie.kafka.enabled", havingValue = "true")
public class KafkaOutboxPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public KafkaOutboxPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${lie.kafka.topic}") String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    public void publish(OutboxMessage message) {
        try {
            String payload = objectMapper.writeValueAsString(message);
            ProducerRecord<String, String> record = new ProducerRecord<>(topic, message.eventType(), payload);
            record.headers().add("eventType", message.eventType().getBytes(StandardCharsets.UTF_8));
            kafkaTemplate.send(record).get();
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize outbox event " + message.id(), exception);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not publish outbox event " + message.id() + " to Kafka", exception);
        }
    }
}
