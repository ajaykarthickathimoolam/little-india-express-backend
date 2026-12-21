package com.littleindiaexpress.catalogue.infrastructure.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.catalogue.application.service.CatalogueApplicationService;
import com.littleindiaexpress.shared.application.event.OutboxMessage;
import com.littleindiaexpress.shared.application.event.OutboxMessageHandler;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CatalogueSearchOutboxHandler implements OutboxMessageHandler {

    private final CatalogueApplicationService catalogue;
    private final ObjectMapper objectMapper;

    public CatalogueSearchOutboxHandler(CatalogueApplicationService catalogue, ObjectMapper objectMapper) {
        this.catalogue = catalogue;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(String eventType) {
        return "ProductPublished".equals(eventType)
                || "ProductArchived".equals(eventType)
                || "PriceChanged".equals(eventType);
    }

    @Override
    public void handle(OutboxMessage message) {
        if ("PriceChanged".equals(message.eventType())) {
            UUID variantId = uuidFrom(message, "variantId");
            if (variantId != null) {
                catalogue.indexPublishedProductForVariant(variantId);
            }
            return;
        }
        UUID productId = uuidFrom(message, "productId");
        if (productId == null) {
            return;
        }
        if ("ProductArchived".equals(message.eventType())) {
            catalogue.removeFromSearch(productId);
            return;
        }
        catalogue.indexPublishedProduct(productId);
    }

    private UUID uuidFrom(OutboxMessage message, String field) {
        try {
            JsonNode payload = objectMapper.readTree(message.payload() == null ? "{}" : message.payload());
            if (payload.hasNonNull(field)) {
                return UUID.fromString(payload.get(field).asText());
            }
        } catch (Exception ignored) {
            // Fall through to the aggregate id.
        }
        try {
            return UUID.fromString(message.aggregateId());
        } catch (Exception exception) {
            return null;
        }
    }
}
