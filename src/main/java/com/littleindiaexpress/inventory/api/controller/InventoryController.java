package com.littleindiaexpress.inventory.api.controller;

import com.littleindiaexpress.inventory.api.request.ReceiveStockRequest;
import com.littleindiaexpress.inventory.api.request.ReserveStockRequest;
import com.littleindiaexpress.inventory.application.command.ReceiveStockCommand;
import com.littleindiaexpress.inventory.application.command.ReserveStockCommand;
import com.littleindiaexpress.inventory.application.dto.ReservationResponse;
import com.littleindiaexpress.inventory.application.dto.StockAvailabilityResponse;
import com.littleindiaexpress.inventory.application.port.in.GetAvailabilityUseCase;
import com.littleindiaexpress.inventory.application.port.in.ReceiveStockUseCase;
import com.littleindiaexpress.inventory.application.port.in.ReserveStockUseCase;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private static final int MAX_VARIANTS = 200;

    private final ReceiveStockUseCase receiveStock;
    private final GetAvailabilityUseCase getAvailability;
    private final ReserveStockUseCase reserveStock;

    public InventoryController(
            ReceiveStockUseCase receiveStock,
            GetAvailabilityUseCase getAvailability,
            ReserveStockUseCase reserveStock
    ) {
        this.receiveStock = receiveStock;
        this.getAvailability = getAvailability;
        this.reserveStock = reserveStock;
    }

    @PostMapping("/stock-items")
    @ResponseStatus(HttpStatus.CREATED)
    public StockAvailabilityResponse receive(@Valid @RequestBody ReceiveStockRequest request) {
        return receiveStock.receive(new ReceiveStockCommand(
                request.variantId(),
                request.onHandQuantity(),
                request.safetyStockQuantity()
        ));
    }

    @GetMapping("/variants/{variantId}/availability")
    public StockAvailabilityResponse availability(@PathVariable UUID variantId) {
        return getAvailability.availability(variantId);
    }

    @GetMapping("/availability")
    public List<StockAvailabilityResponse> availabilityFor(
            @RequestParam(name = "variantIds", defaultValue = "") List<UUID> variantIds
    ) {
        if (variantIds.size() > MAX_VARIANTS) {
            throw new BusinessException("TOO_MANY_VARIANTS", "Ask for at most " + MAX_VARIANTS + " variants at once");
        }
        return getAvailability.availabilityFor(variantIds);
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponse reserve(@Valid @RequestBody ReserveStockRequest request) {
        return reserveStock.reserve(new ReserveStockCommand(
                request.variantId(),
                request.quantity(),
                request.idempotencyKey()
        ));
    }
}
