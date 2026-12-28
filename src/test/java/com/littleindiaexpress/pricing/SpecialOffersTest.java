package com.littleindiaexpress.pricing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class SpecialOffersTest {

    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void liveOfferDiscountsPricesUntilItExpires() throws Exception {
        Product product = publishedProduct(1000);
        Instant now = Instant.now();

        JsonNode created = json(mockMvc.perform(campaign(HttpMethod.POST, "/api/v1/admin/offers",
                        body(product.id(), 25, now.minusSeconds(60), now.plus(Duration.ofDays(1))), true).with(admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("LIVE"))
                .andReturn().getResponse().getContentAsString());
        String campaignId = created.get("campaignId").asText();
        String bannerId = created.get("bannerId").asText();

        mockMvc.perform(get("/api/v1/offers/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].campaignId").value(campaignId))
                .andExpect(jsonPath("$[0].items[0].regularMinor").value(1000))
                .andExpect(jsonPath("$[0].items[0].offerMinor").value(750));
        mockMvc.perform(get("/api/v1/offers/banners/{id}", bannerId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(PNG));

        mockMvc.perform(get("/api/v1/pricing/prices").param("variantIds", product.variantId()))
                .andExpect(jsonPath("$[0].amountMinor").value(750))
                .andExpect(jsonPath("$[0].compareAtMinor").value(1000));
        mockMvc.perform(get("/api/v1/admin/pricing/prices").param("variantIds", product.variantId()).with(admin()))
                .andExpect(jsonPath("$[0].amountMinor").value(1000))
                .andExpect(jsonPath("$[0].compareAtMinor").value(nullValue()));

        mockMvc.perform(campaign(HttpMethod.POST, "/api/v1/admin/offers",
                        body(product.id(), 10, now, now.plus(Duration.ofHours(2))), true).with(admin()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_OFFER"));

        mockMvc.perform(campaign(HttpMethod.PUT, "/api/v1/admin/offers/" + campaignId,
                        body(product.id(), 50, now.minusSeconds(60), now.plus(Duration.ofDays(1))), false).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bannerId").value(bannerId));
        mockMvc.perform(get("/api/v1/pricing/prices").param("variantIds", product.variantId()))
                .andExpect(jsonPath("$[0].amountMinor").value(500));

        mockMvc.perform(patch("/api/v1/admin/offers/{id}/enabled", campaignId).with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                .andExpect(jsonPath("$.status").value("DISABLED"));
        mockMvc.perform(get("/api/v1/pricing/prices").param("variantIds", product.variantId()))
                .andExpect(jsonPath("$[0].amountMinor").value(1000));
        mockMvc.perform(patch("/api/v1/admin/offers/{id}/enabled", campaignId).with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true}"))
                .andExpect(jsonPath("$.status").value("LIVE"));

        jdbcTemplate.update("UPDATE pricing.offer_campaigns SET starts_at = now() - interval '2 days', ends_at = now() - interval '1 day' WHERE id = ?::uuid",
                campaignId);
        mockMvc.perform(get("/api/v1/offers/active")).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/v1/pricing/prices").param("variantIds", product.variantId()))
                .andExpect(jsonPath("$[0].amountMinor").value(1000))
                .andExpect(jsonPath("$[0].compareAtMinor").value(nullValue()));
        mockMvc.perform(get("/api/v1/admin/offers").with(admin()))
                .andExpect(jsonPath("$[?(@.campaignId == '%s')].status".formatted(campaignId)).value("EXPIRED"));

        mockMvc.perform(delete("/api/v1/admin/offers/{id}", campaignId).with(admin())).andExpect(status().isNoContent());
        Integer banners = jdbcTemplate.queryForObject("SELECT count(*) FROM pricing.offer_banners WHERE id = ?::uuid", Integer.class, bannerId);
        assertThat(banners).isZero();
    }

    @Test
    void scheduledOffersStayHiddenAndOnlyAdminsManageOffers() throws Exception {
        Product product = publishedProduct(800);
        Instant start = Instant.now().plus(Duration.ofDays(1));
        String payload = body(product.id(), 10, start, start.plus(Duration.ofDays(1)));

        mockMvc.perform(campaign(HttpMethod.POST, "/api/v1/admin/offers", payload, true).with(user("shopper").roles("CUSTOMER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(campaign(HttpMethod.POST, "/api/v1/admin/offers", payload, false).with(admin()))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(campaign(HttpMethod.POST, "/api/v1/admin/offers", body(product.id(), 95, start, start.plusSeconds(60)), true).with(admin()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(campaign(HttpMethod.POST, "/api/v1/admin/offers", payload, true).with(admin()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
        mockMvc.perform(get("/api/v1/pricing/prices").param("variantIds", product.variantId()))
                .andExpect(jsonPath("$[0].amountMinor").value(800));
    }

    private record Product(String id, String variantId) {
    }

    private Product publishedProduct(long amountMinor) throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String categoryId = send("/api/v1/admin/catalogue/categories", "{\"name\":\"Rice %s\"}".formatted(suffix)).get("categoryId").asText();
        String productId = send("/api/v1/admin/catalogue/products",
                "{\"categoryId\":\"%s\",\"name\":\"Basmati %s\"}".formatted(categoryId, suffix)).get("productId").asText();
        String variantId = send("/api/v1/admin/catalogue/products/" + productId + "/variants",
                "{\"sku\":\"OFF-%s\",\"label\":\"5 kg\"}".formatted(suffix)).get("variants").get(0).get("variantId").asText();
        mockMvc.perform(post("/api/v1/admin/catalogue/products/{id}/publish", productId).with(admin())).andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/admin/pricing/variants/{id}/price", variantId).with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amountMinor\":%d}".formatted(amountMinor)))
                .andExpect(status().isOk());
        return new Product(productId, variantId);
    }

    private JsonNode send(String path, String payload) throws Exception {
        return json(mockMvc.perform(post(path).with(admin()).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private JsonNode json(String body) throws Exception {
        return objectMapper.readTree(body);
    }

    private static String body(String productId, int discount, Instant start, Instant end) {
        return """
                {"title":"Mega Savings at Little India Express!","startsAt":"%s","endsAt":"%s","enabled":true,
                 "items":[{"productId":"%s","title":"Basmati deal","discountPercent":%d}]}
                """.formatted(start, end, productId, discount);
    }

    private static MockMultipartHttpServletRequestBuilder campaign(HttpMethod method, String path, String payload, boolean withBanner) {
        MockMultipartHttpServletRequestBuilder request = multipart(method, path)
                .file(new MockMultipartFile("campaign", "", MediaType.APPLICATION_JSON_VALUE, payload.getBytes(StandardCharsets.UTF_8)));
        if (withBanner) {
            request.file(new MockMultipartFile("banner", "banner.png", MediaType.IMAGE_PNG_VALUE, PNG));
        }
        return request;
    }

    private static RequestPostProcessor admin() {
        return user("admin").roles("ADMIN");
    }
}
