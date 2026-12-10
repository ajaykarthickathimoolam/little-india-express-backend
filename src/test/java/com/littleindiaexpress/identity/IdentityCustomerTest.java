package com.littleindiaexpress.identity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class IdentityCustomerTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerAndLoginIssueTokens() throws Exception {
        String email = "priya-" + UUID.randomUUID() + "@example.com";

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("Priya Shah", email, "pantry-door")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"pantry-door"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void shortPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("Asha Patel", "asha-" + UUID.randomUUID() + "@example.com", "short")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD"));
    }

    @Test
    void customerCannotDeleteAnotherCustomersAddress() throws Exception {
        String firstToken = register("Meera Iyer");
        String secondToken = register("Anil Desai");
        MvcResult created = mockMvc.perform(post("/api/v1/customers/me/addresses")
                        .header("Authorization", "Bearer " + firstToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"line1":"18 Temple Road","city":"Edison","region":"NJ","postalCode":"08817"}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String addressId = objectMapper.readTree(created.getResponse().getContentAsString()).get("addressId").asText();

        mockMvc.perform(delete("/api/v1/customers/me/addresses/{addressId}", addressId)
                        .header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ADDRESS_NOT_OWNED"));

        mockMvc.perform(get("/api/v1/customers/me/addresses")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].addressId").value(addressId));
    }

    @Test
    void adminCanListCustomersAndACustomerCannot() throws Exception {
        String email = "kavya-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("Kavya Nair", email, "pantry-door")))
                .andExpect(status().isCreated());
        String customerToken = login(email);

        mockMvc.perform(get("/api/v1/admin/customers")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        String adminToken = login("admin@littleindiaexpress.local", "LocalAdmin1");
        mockMvc.perform(get("/api/v1/admin/customers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(email)))
                .andExpect(content().string(containsString("Kavya Nair")));
    }

    @Test
    void availabilityStaysPublicAndInventoryWritesRequireAnAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/inventory/variants/{variantId}/availability", UUID.randomUUID()))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/inventory/stock-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"variantId":"%s","onHandQuantity":1,"safetyStockQuantity":0}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isUnauthorized());
    }

    private String register(String fullName) throws Exception {
        String email = fullName.toLowerCase().replace(" ", "-") + "-" + UUID.randomUUID() + "@example.com";
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(fullName, email, "pantry-door")))
                .andExpect(status().isCreated())
                .andReturn();
        return token(result, "accessToken");
    }

    private String login(String email) throws Exception {
        return login(email, "pantry-door");
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return token(result, "accessToken");
    }

    private String token(MvcResult result, String field) throws Exception {
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get(field).asText();
    }

    private static String registerJson(String fullName, String email, String password) {
        return """
                {"fullName":"%s","email":"%s","password":"%s","phone":"555-0100"}
                """.formatted(fullName, email, password);
    }
}
