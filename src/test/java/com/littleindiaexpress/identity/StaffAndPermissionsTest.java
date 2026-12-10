package com.littleindiaexpress.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class StaffAndPermissionsTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void adminCanCreateDeliveryUserAndDeliveryCannotManageStaff() throws Exception {
        String adminToken = login("admin@littleindiaexpress.local", "LocalAdmin1");

        mockMvc.perform(get("/api/v1/admin/staff")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        String driverEmail = "driver-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/v1/admin/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"DriverPass1","roleName":"DELIVERY"}
                                """.formatted(driverEmail)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(driverEmail))
                .andExpect(jsonPath("$.roles", hasItem("DELIVERY")));

        String driverToken = login(driverEmail, "DriverPass1");

        mockMvc.perform(get("/api/v1/admin/deliveries")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/staff")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/customers")
                        .header("Authorization", "Bearer " + driverToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCannotOpenStaffOrDeliveryAdmin() throws Exception {
        String email = "shopper-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Shopper","email":"%s","password":"ShopperPass1","phone":"555-0100"}
                                """.formatted(email)))
                .andExpect(status().isCreated());
        String token = login(email, "ShopperPass1");

        mockMvc.perform(get("/api/v1/admin/staff")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/deliveries")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
