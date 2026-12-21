package com.littleindiaexpress.catalogue.infrastructure.search;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.littleindiaexpress.catalogue.application.dto.ProductResponse;
import com.littleindiaexpress.catalogue.application.dto.VariantResponse;
import com.littleindiaexpress.catalogue.application.port.out.CatalogueSearchIndex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
@ConditionalOnProperty(name = "lie.search.enabled", havingValue = "true")
public class OpenSearchCatalogueIndex implements CatalogueSearchIndex {

    private static final Logger log = LoggerFactory.getLogger(OpenSearchCatalogueIndex.class);

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private final String index;
    private final AtomicBoolean indexReady = new AtomicBoolean(false);

    public OpenSearchCatalogueIndex(
            ObjectMapper objectMapper,
            @Value("${lie.search.url}") String baseUrl,
            @Value("${lie.search.index}") String index
    ) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl.replaceAll("/$", "");
        this.index = index;
    }

    @Override
    public boolean available() {
        try {
            HttpResponse<String> ping = send("GET", "/", null);
            if (ping.statusCode() >= 400) {
                throw new IllegalStateException("OpenSearch ping failed: HTTP " + ping.statusCode());
            }
            ensureIndex();
            return true;
        } catch (Exception exception) {
            indexReady.set(false);
            log.warn("Catalogue search is unavailable: {}", exception.toString());
            return false;
        }
    }

    @Override
    public void upsert(ProductResponse product, String categoryName, String categorySlug) {
        try {
            ensureIndex();
            ObjectNode doc = objectMapper.createObjectNode();
            doc.put("productId", product.productId().toString());
            doc.put("categoryId", product.categoryId().toString());
            doc.put("name", product.name());
            doc.put("slug", product.slug());
            doc.put("description", product.description() == null ? "" : product.description());
            doc.put("imageUrl", product.imageUrl() == null ? "" : product.imageUrl());
            doc.put("status", product.status());
            doc.put("categoryName", categoryName == null ? "" : categoryName);
            doc.put("categorySlug", categorySlug == null ? "" : categorySlug);
            ArrayNode skus = doc.putArray("skus");
            ArrayNode labels = doc.putArray("labels");
            for (VariantResponse variant : product.variants()) {
                skus.add(variant.sku());
                labels.add(variant.label());
            }
            request("PUT", "/" + index + "/_doc/" + product.productId() + "?refresh=true", objectMapper.writeValueAsString(doc));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not index product " + product.productId(), exception);
        }
    }

    @Override
    public void delete(UUID productId) {
        try {
            ensureIndex();
            request("DELETE", "/" + index + "/_doc/" + productId + "?refresh=true", null);
        } catch (Exception exception) {
            log.warn("Could not delete product {} from search: {}", productId, exception.getMessage());
        }
    }

    @Override
    public void reset() {
        try {
            request("DELETE", "/" + index, null);
        } catch (Exception exception) {
            log.warn("Could not reset catalogue search index: {}", exception.toString());
        }
        indexReady.set(false);
        ensureIndex();
    }

    @Override
    public Optional<List<UUID>> search(String query, String categorySlug) {
        try {
            ensureIndex();
            ObjectNode body = objectMapper.createObjectNode();
            ObjectNode bool = body.putObject("query").putObject("bool");
            ArrayNode must = bool.putArray("must");
            if (query != null && !query.isBlank()) {
                ObjectNode multi = must.addObject().putObject("multi_match");
                multi.put("query", query.trim());
                multi.putArray("fields").add("name^3").add("description").add("skus").add("labels").add("categoryName");
                multi.put("fuzziness", "AUTO");
            } else {
                must.addObject().putObject("match_all");
            }
            if (categorySlug != null && !categorySlug.isBlank()) {
                bool.putArray("filter").addObject().putObject("term").put("categorySlug", categorySlug);
            }
            body.put("size", 200);
            String response = request("POST", "/" + index + "/_search", objectMapper.writeValueAsString(body));
            JsonNode hits = objectMapper.readTree(response).path("hits").path("hits");
            List<UUID> ids = new ArrayList<>();
            for (JsonNode hit : hits) {
                String id = hit.path("_id").asText(null);
                if (id != null && !id.isBlank()) {
                    ids.add(UUID.fromString(id));
                }
            }
            return Optional.of(ids);
        } catch (Exception exception) {
            indexReady.set(false);
            log.warn("Catalogue search query failed, falling back to Postgres: {}", exception.toString());
            return Optional.empty();
        }
    }

    private void ensureIndex() {
        if (indexReady.get()) {
            return;
        }
        synchronized (indexReady) {
            if (indexReady.get()) {
                return;
            }
            try {
                HttpResponse<String> exists = send("HEAD", "/" + index, null);
                if (exists.statusCode() == 404) {
                    ObjectNode mapping = objectMapper.createObjectNode();
                    ObjectNode properties = mapping.putObject("mappings").putObject("properties");
                    properties.putObject("name").put("type", "text");
                    properties.putObject("description").put("type", "text");
                    properties.putObject("skus").put("type", "text");
                    properties.putObject("labels").put("type", "text");
                    properties.putObject("categoryName").put("type", "text");
                    properties.putObject("categorySlug").put("type", "keyword");
                    properties.putObject("status").put("type", "keyword");
                    request("PUT", "/" + index, objectMapper.writeValueAsString(mapping));
                } else if (exists.statusCode() >= 400) {
                    throw new IllegalStateException("OpenSearch index check failed: HTTP " + exists.statusCode());
                }
                indexReady.set(true);
            } catch (IllegalStateException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new IllegalStateException("OpenSearch is not reachable at " + baseUrl, exception);
            }
        }
    }

    private String request(String method, String path, String body) throws Exception {
        HttpResponse<String> response = send(method, path, body);
        if (response.statusCode() >= 400 && !(method.equals("DELETE") && response.statusCode() == 404)) {
            throw new IllegalStateException("OpenSearch " + method + " " + path + " failed: HTTP " + response.statusCode());
        }
        return response.body();
    }

    private HttpResponse<String> send(String method, String path, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(5));
        if (body == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
        }
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
