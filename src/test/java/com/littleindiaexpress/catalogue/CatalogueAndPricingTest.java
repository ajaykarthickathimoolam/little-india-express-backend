package com.littleindiaexpress.catalogue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class CatalogueAndPricingTest {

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
    void adminPublishesAPricedProductThatShoppersCanSee() throws Exception {
        String suffix = shortId();
        String categoryId = createCategory("Rice " + suffix);
        String productId = createProduct(categoryId, "Royal Basmati " + suffix);

        mockMvc.perform(post("/api/v1/admin/catalogue/products/{id}/publish", productId).with(admin()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_PUBLISHABLE"));

        String variantId = addVariant(productId, "BAS-" + suffix, "5 kg");

        mockMvc.perform(get("/api/v1/catalogue/products").param("category", "rice-" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        mockMvc.perform(post("/api/v1/admin/catalogue/products/{id}/publish", productId).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        setPrice(variantId, 1250);
        setPrice(variantId, 1199);

        mockMvc.perform(get("/api/v1/catalogue/products").param("category", "rice-" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].variants[0].variantId").value(variantId));
        mockMvc.perform(get("/api/v1/pricing/prices").param("variantIds", variantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amountMinor").value(1199))
                .andExpect(jsonPath("$[0].compareAtMinor").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$[0].currency").value("USD"));

        Integer history = jdbcTemplate.queryForObject(
                "select count(*) from pricing.variant_prices where variant_id = ?::uuid", Integer.class, variantId);
        Integer open = jdbcTemplate.queryForObject(
                "select count(*) from pricing.variant_prices where variant_id = ?::uuid and effective_to is null",
                Integer.class, variantId);
        assertThat(history).isEqualTo(2);
        assertThat(open).isEqualTo(1);

        Integer events = jdbcTemplate.queryForObject(
                "select count(*) from shared.outbox_events where event_type in ('ProductPublished', 'PriceChanged') "
                        + "and aggregate_id in (?, ?)",
                Integer.class, productId, variantId);
        assertThat(events).isEqualTo(3);
    }

    @Test
    void adminCanSetAndClearACompareAtSalePrice() throws Exception {
        String suffix = shortId();
        String categoryId = createCategory("Sale " + suffix);
        String productId = createProduct(categoryId, "Sale Rice " + suffix);
        String variantId = addVariant(productId, "SALE-" + suffix, "5 kg");

        mockMvc.perform(put("/api/v1/admin/pricing/variants/{id}/price", variantId)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountMinor\":999,\"compareAtMinor\":999}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_PRICE"));

        mockMvc.perform(put("/api/v1/admin/pricing/variants/{id}/price", variantId)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountMinor\":999,\"compareAtMinor\":1299}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountMinor").value(999))
                .andExpect(jsonPath("$.compareAtMinor").value(1299));

        mockMvc.perform(get("/api/v1/pricing/prices").param("variantIds", variantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amountMinor").value(999))
                .andExpect(jsonPath("$[0].compareAtMinor").value(1299));

        mockMvc.perform(put("/api/v1/admin/pricing/variants/{id}/price", variantId)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountMinor\":999}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountMinor").value(999))
                .andExpect(jsonPath("$.compareAtMinor").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void skuMustBeUniqueAcrossProducts() throws Exception {
        String suffix = shortId();
        String categoryId = createCategory("Atta " + suffix);
        String first = createProduct(categoryId, "Chakki Atta " + suffix);
        String second = createProduct(categoryId, "Multigrain Atta " + suffix);
        addVariant(first, "ATTA-" + suffix, "10 kg");

        mockMvc.perform(post("/api/v1/admin/catalogue/products/{id}/variants", second)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"atta-%s","label":"10 kg"}
                                """.formatted(suffix)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SKU_EXISTS"));
    }

    @Test
    void catalogueWritesNeedAnAdminButReadsArePublic() throws Exception {
        mockMvc.perform(post("/api/v1/admin/catalogue/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Spices\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/admin/pricing/variants/{id}/price", UUID.randomUUID())
                        .with(user("shopper").roles("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountMinor\":100}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/catalogue/categories")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/catalogue/images/{id}", UUID.randomUUID())).andExpect(status().isNotFound());
        mockMvc.perform(multipart("/api/v1/admin/catalogue/products/{id}/image", UUID.randomUUID())
                        .file(new MockMultipartFile("image", "photo.png", MediaType.IMAGE_PNG_VALUE, PNG)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/pricing/prices").param("variantIds", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/v1/inventory/availability").param("variantIds", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void adminCanStoreAProductPhotoAsABlob() throws Exception {
        String suffix = shortId();
        String categoryId = createCategory("Photos " + suffix);
        String productId = createProduct(categoryId, "Photo Rice " + suffix);
        addVariant(productId, "PHOTO-" + suffix, "5 kg");

        String uploaded = mockMvc.perform(multipart("/api/v1/admin/catalogue/products/{id}/image", productId)
                        .file(new MockMultipartFile("image", "photo.png", MediaType.IMAGE_PNG_VALUE, PNG))
                        .with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl", startsWith("/api/v1/catalogue/images/")))
                .andReturn().getResponse().getContentAsString();
        String imageUrl = objectMapper.readTree(uploaded).get("imageUrl").asText();
        String imageId = imageUrl.substring(imageUrl.lastIndexOf('/') + 1);

        mockMvc.perform(get("/api/v1/catalogue/images/{id}", imageId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));
        mockMvc.perform(get("/api/v1/catalogue/images/{id}/thumb", imageId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));

        Integer stored = jdbcTemplate.queryForObject(
                "select count(*) from catalogue.product_images where product_id = ?::uuid", Integer.class, productId);
        assertThat(stored).isEqualTo(1);

        String replaced = mockMvc.perform(multipart("/api/v1/admin/catalogue/products/{id}/image", productId)
                        .file(new MockMultipartFile("image", "photo.png", MediaType.IMAGE_PNG_VALUE, PNG))
                        .with(admin()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String nextUrl = objectMapper.readTree(replaced).get("imageUrl").asText();
        assertThat(nextUrl).isNotEqualTo(imageUrl);
        mockMvc.perform(get("/api/v1/catalogue/images/{id}", imageId)).andExpect(status().isNotFound());

        mockMvc.perform(multipart("/api/v1/admin/catalogue/products/{id}/image", productId)
                        .file(new MockMultipartFile("image", "photo.svg", "image/svg+xml", "<svg/>".getBytes()))
                        .with(admin()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_CATALOGUE_STATE"));

        mockMvc.perform(post("/api/v1/admin/catalogue/products/{id}/publish", productId).with(admin()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/catalogue/products").param("category", "photos-" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].imageUrl").value(nextUrl));
        mockMvc.perform(get("/api/v1/catalogue/products/slug/{slug}", "photo-rice-" + suffix))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value(nextUrl));
        mockMvc.perform(get("/api/v1/catalogue/images/{id}", imageId)).andExpect(status().isNotFound());
    }

    private String createCategory(String name) throws Exception {
        return field(mockMvc.perform(post("/api/v1/admin/catalogue/categories")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\"}".formatted(name)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "categoryId");
    }

    private String createProduct(String categoryId, String name) throws Exception {
        return field(mockMvc.perform(post("/api/v1/admin/catalogue/products")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":"%s","name":"%s","description":"Long grain"}
                                """.formatted(categoryId, name)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString(), "productId");
    }

    private String addVariant(String productId, String sku, String label) throws Exception {
        String body = mockMvc.perform(post("/api/v1/admin/catalogue/products/{id}/variants", productId)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"%s\",\"label\":\"%s\"}".formatted(sku, label)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode variants = objectMapper.readTree(body).get("variants");
        return variants.get(variants.size() - 1).get("variantId").asText();
    }

    private void setPrice(String variantId, long amountMinor) throws Exception {
        mockMvc.perform(put("/api/v1/admin/pricing/variants/{id}/price", variantId)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amountMinor\":%d}".formatted(amountMinor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountMinor").value(amountMinor));
    }

    private String field(String json, String name) throws Exception {
        return objectMapper.readTree(json).get(name).asText();
    }

    private static RequestPostProcessor admin() {
        return user("admin").roles("ADMIN");
    }

    private static String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
