package com.littleindiaexpress.ordering;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class CartAndOrderingTest {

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
    void shopperChecksOutAndStaffConfirmsWhileStockIsHeld() throws Exception {
        String suffix = shortId();
        Shopper shopper = registerShopper("Asha " + suffix, "asha-" + suffix + "@example.com");
        String variantId = publishPricedVariant("Basmati " + suffix, "BAS-" + suffix, 1199);
        receiveStock(variantId, 10, 2);

        mockMvc.perform(post("/api/v1/cart/items").with(customer(shopper.userId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":\"%s\",\"quantity\":2}".formatted(variantId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readyForCheckout").value(true))
                .andExpect(jsonPath("$.subtotalMinor").value(2398));

        String orderId = field(mockMvc.perform(post("/api/v1/orders").with(customer(shopper.userId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":\"%s\",\"idempotencyKey\":\"checkout-%s\",\"paymentMethod\":\"ONLINE\"}"
                                .formatted(shopper.addressId(), suffix)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.totalMinor").value(2398))
                .andExpect(jsonPath("$.delivery.line1").value("12 Spice Lane"))
                .andReturn().getResponse().getContentAsString(), "orderId");

        mockMvc.perform(post("/api/v1/orders").with(customer(shopper.userId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":\"%s\",\"idempotencyKey\":\"checkout-%s\",\"paymentMethod\":\"ONLINE\"}"
                                .formatted(shopper.addressId(), suffix)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value(orderId));

        mockMvc.perform(get("/api/v1/cart").with(customer(shopper.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        mockMvc.perform(get("/api/v1/inventory/variants/{id}/availability", variantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(6));

        String reservationStatus = jdbcTemplate.queryForObject(
                "select status from inventory.stock_reservations where idempotency_key = ?",
                String.class,
                "order:" + orderId + ":" + variantId);
        assertThat(reservationStatus).isEqualTo("COMMITTED");

        mockMvc.perform(post("/api/v1/admin/orders/{id}/confirm", orderId).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(post("/api/v1/orders/{id}/cancel", orderId).with(customer(shopper.userId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_ORDER_STATE"));

        Integer events = jdbcTemplate.queryForObject(
                "select count(*) from shared.outbox_events where event_type in ('OrderPlaced', 'OrderConfirmed') "
                        + "and aggregate_id = ?",
                Integer.class,
                orderId);
        assertThat(events).isEqualTo(2);
    }

    @Test
    void cancellingAPlacedOrderReturnsTheStock() throws Exception {
        String suffix = shortId();
        Shopper shopper = registerShopper("Raj " + suffix, "raj-" + suffix + "@example.com");
        String variantId = publishPricedVariant("Toor Dal " + suffix, "DAL-" + suffix, 899);
        receiveStock(variantId, 5, 1);

        mockMvc.perform(post("/api/v1/cart/items").with(customer(shopper.userId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":\"%s\",\"quantity\":3}".formatted(variantId)))
                .andExpect(status().isOk());

        String orderId = field(mockMvc.perform(post("/api/v1/orders").with(customer(shopper.userId()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":\"%s\",\"idempotencyKey\":\"cancel-%s\",\"paymentMethod\":\"ONLINE\"}"
                                .formatted(shopper.addressId(), suffix)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "orderId");

        mockMvc.perform(post("/api/v1/orders/{id}/cancel", orderId).with(customer(shopper.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/inventory/variants/{id}/availability", variantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(4));
    }

    private Shopper registerShopper(String fullName, String email) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"%s","email":"%s","phone":"555-0100","password":"ShopperPass1"}
                                """.formatted(fullName, email)))
                .andExpect(status().isCreated());

        UUID userId = jdbcTemplate.queryForObject(
                "select id from identity.users where email = ?", UUID.class, email);
        assertThat(userId).isNotNull();

        String addressId = field(mockMvc.perform(post("/api/v1/customers/me/addresses")
                        .with(customer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"line1":"12 Spice Lane","city":"Austin","region":"TX","postalCode":"78701"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "addressId");
        return new Shopper(userId, addressId);
    }

    private String publishPricedVariant(String productName, String sku, long priceMinor) throws Exception {
        String categoryId = field(mockMvc.perform(post("/api/v1/admin/catalogue/categories").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\"}".formatted(productName + " Shelf")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "categoryId");
        String productId = field(mockMvc.perform(post("/api/v1/admin/catalogue/products").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categoryId\":\"%s\",\"name\":\"%s\"}".formatted(categoryId, productName)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "productId");
        mockMvc.perform(post("/api/v1/admin/catalogue/products/{id}/variants", productId)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"%s\",\"label\":\"1 kg\"}".formatted(sku)))
                .andExpect(status().isCreated());
        JsonNode product = objectMapper.readTree(mockMvc.perform(post(
                        "/api/v1/admin/catalogue/products/{id}/publish", productId).with(admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        String variantId = product.get("variants").get(0).get("variantId").asText();
        mockMvc.perform(put("/api/v1/admin/pricing/variants/{id}/price", variantId).with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountMinor\":%d}".formatted(priceMinor)))
                .andExpect(status().isOk());
        return variantId;
    }

    private void receiveStock(String variantId, int onHand, int safety) throws Exception {
        mockMvc.perform(post("/api/v1/inventory/stock-items").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"variantId":"%s","onHandQuantity":%d,"safetyStockQuantity":%d}
                                """.formatted(variantId, onHand, safety)))
                .andExpect(status().isCreated());
    }

    private String field(String json, String name) throws Exception {
        return objectMapper.readTree(json).get(name).asText();
    }

    private static RequestPostProcessor admin() {
        return user("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa").roles("ADMIN");
    }

    private static RequestPostProcessor customer(UUID userId) {
        return user(userId.toString()).roles("CUSTOMER");
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private record Shopper(UUID userId, String addressId) {
    }
}
