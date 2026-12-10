package com.littleindiaexpress.inventory;

import com.littleindiaexpress.inventory.application.command.ReceiveStockCommand;
import com.littleindiaexpress.inventory.application.command.ReserveStockCommand;
import com.littleindiaexpress.inventory.application.dto.ReservationResponse;
import com.littleindiaexpress.inventory.application.dto.StockAvailabilityResponse;
import com.littleindiaexpress.inventory.application.port.in.GetAvailabilityUseCase;
import com.littleindiaexpress.inventory.application.port.in.ReceiveStockUseCase;
import com.littleindiaexpress.inventory.application.port.in.ReserveStockUseCase;
import com.littleindiaexpress.inventory.domain.exception.InsufficientStockException;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class InventoryReservationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private ReceiveStockUseCase receiveStock;

    @Autowired
    private ReserveStockUseCase reserveStock;

    @Autowired
    private GetAvailabilityUseCase availability;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void reserveReducesAvailableStockAndWritesOneOutboxEvent() {
        UUID variantId = UUID.randomUUID();
        receiveStock.receive(new ReceiveStockCommand(variantId, 10, 2));

        ReservationResponse reservation = reserveStock.reserve(new ReserveStockCommand(variantId, 3, "checkout-" + variantId));

        assertThat(reservation.quantity()).isEqualTo(3);
        assertThat(reservation.availableQuantity()).isEqualTo(5);
        assertThat(availability.availability(variantId).availableQuantity()).isEqualTo(5);
        Integer events = jdbcTemplate.queryForObject(
                "select count(*) from shared.outbox_events where event_type = 'StockReserved' and payload like ?",
                Integer.class,
                "%" + variantId + "%"
        );
        assertThat(events).isEqualTo(1);
    }

    @Test
    void repeatingAnIdempotencyKeyDoesNotReserveTwice() {
        UUID variantId = UUID.randomUUID();
        receiveStock.receive(new ReceiveStockCommand(variantId, 5, 0));

        ReservationResponse first = reserveStock.reserve(new ReserveStockCommand(variantId, 2, "same-key"));
        ReservationResponse second = reserveStock.reserve(new ReserveStockCommand(variantId, 2, "same-key"));

        assertThat(second.reservationId()).isEqualTo(first.reservationId());
        assertThat(availability.availability(variantId).availableQuantity()).isEqualTo(3);
        Integer reservations = jdbcTemplate.queryForObject(
                "select count(*) from inventory.stock_reservations where variant_id = ?",
                Integer.class,
                variantId
        );
        assertThat(reservations).isEqualTo(1);
    }

    @Test
    void unknownVariantCannotBeReserved() {
        assertThatThrownBy(() -> reserveStock.reserve(new ReserveStockCommand(UUID.randomUUID(), 1, "missing")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void onlyOneConcurrentReservationCanTakeTheLastUnit() throws Exception {
        UUID variantId = UUID.randomUUID();
        receiveStock.receive(new ReceiveStockCommand(variantId, 1, 0));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> reserveOne(variantId, "race-a"));
            Future<Boolean> second = executor.submit(() -> reserveOne(variantId, "race-b"));
            int wins = (first.get(15, TimeUnit.SECONDS) ? 1 : 0) + (second.get(15, TimeUnit.SECONDS) ? 1 : 0);

            assertThat(wins).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }

        StockAvailabilityResponse stock = availability.availability(variantId);
        assertThat(stock.availableQuantity()).isZero();
        assertThat(stock.reservedQuantity()).isEqualTo(1);
        Integer reservations = jdbcTemplate.queryForObject(
                "select count(*) from inventory.stock_reservations where variant_id = ?",
                Integer.class,
                variantId
        );
        assertThat(reservations).isEqualTo(1);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void httpReservationConflictLeavesStockUnchanged() throws Exception {
        UUID variantId = UUID.randomUUID();
        String body = """
                {"variantId":"%s","onHandQuantity":1,"safetyStockQuantity":0}
                """.formatted(variantId);
        mockMvc.perform(post("/api/v1/inventory/stock-items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availableQuantity").value(1));

        String reservation = """
                {"variantId":"%s","quantity":1,"idempotencyKey":"http-%s"}
                """.formatted(variantId, variantId);
        mockMvc.perform(post("/api/v1/inventory/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservation))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availableQuantity").value(0));

        mockMvc.perform(post("/api/v1/inventory/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"variantId":"%s","quantity":1,"idempotencyKey":"http-again-%s"}
                                """.formatted(variantId, variantId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        mockMvc.perform(get("/api/v1/inventory/variants/{variantId}/availability", variantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableQuantity").value(0));
    }

    private boolean reserveOne(UUID variantId, String idempotencyKey) {
        try {
            reserveStock.reserve(new ReserveStockCommand(variantId, 1, idempotencyKey));
            return true;
        } catch (InsufficientStockException exception) {
            return false;
        }
    }
}
