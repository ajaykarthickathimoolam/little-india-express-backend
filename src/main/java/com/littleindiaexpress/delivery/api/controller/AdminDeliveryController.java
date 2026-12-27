package com.littleindiaexpress.delivery.api.controller;

import com.littleindiaexpress.delivery.api.request.AssignDriverRequest;
import com.littleindiaexpress.delivery.api.request.CompleteDeliveryRequest;
import com.littleindiaexpress.delivery.api.request.FailDeliveryRequest;
import com.littleindiaexpress.delivery.application.dto.DeliveryResponse;
import com.littleindiaexpress.delivery.application.dto.DeliverySummaryResponse;
import com.littleindiaexpress.delivery.application.dto.OtpStatusResponse;
import com.littleindiaexpress.delivery.application.port.in.ManageDeliveryUseCase;
import com.littleindiaexpress.identity.application.port.in.DeliveryDriverSummary;
import com.littleindiaexpress.shared.infrastructure.web.CurrentUser;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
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
@RequestMapping("/api/v1/admin/deliveries")
public class AdminDeliveryController {

    private static final int MAX_LIMIT = 200;

    private final ManageDeliveryUseCase deliveries;

    public AdminDeliveryController(ManageDeliveryUseCase deliveries) {
        this.deliveries = deliveries;
    }

    @PostMapping("/fulfilments/{fulfilmentId}")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryResponse create(@PathVariable UUID fulfilmentId) {
        requireAdminOrManager();
        return deliveries.createFromFulfilment(fulfilmentId);
    }

    @GetMapping("/drivers")
    public List<DeliveryDriverSummary> drivers() {
        requireAdminOrManager();
        return deliveries.listDrivers();
    }

    @GetMapping
    public List<DeliverySummaryResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID driverUserId,
            @RequestParam(defaultValue = "50") int limit
    ) {
        UUID scopedDriver = scopeDriverFilter(driverUserId);
        return deliveries.list(status, scopedDriver, Math.clamp(limit, 1, MAX_LIMIT));
    }

    @GetMapping("/{deliveryId}")
    public DeliveryResponse get(@PathVariable UUID deliveryId) {
        DeliveryResponse delivery = deliveries.get(deliveryId);
        ensureCanView(delivery);
        return delivery;
    }

    @PostMapping("/{deliveryId}/assign")
    public DeliveryResponse assign(@PathVariable UUID deliveryId, @Valid @RequestBody AssignDriverRequest request) {
        requireAdminOrManager();
        return deliveries.assign(deliveryId, request.driverUserId());
    }

    @PostMapping("/{deliveryId}/dispatch")
    public DeliveryResponse dispatch(@PathVariable UUID deliveryId) {
        DeliveryResponse existing = deliveries.get(deliveryId);
        ensureCanOperate(existing);
        return deliveries.dispatch(deliveryId);
    }

    @PostMapping("/{deliveryId}/complete")
    public DeliveryResponse complete(
            @PathVariable UUID deliveryId,
            @RequestBody(required = false) CompleteDeliveryRequest request
    ) {
        DeliveryResponse existing = deliveries.get(deliveryId);
        ensureCanOperate(existing);
        return deliveries.complete(
                deliveryId,
                request == null ? null : request.otp(),
                request != null && Boolean.TRUE.equals(request.cashCollected()),
                CurrentUser.id()
        );
    }

    @PostMapping("/{deliveryId}/otp/resend")
    public DeliveryResponse resendOtp(@PathVariable UUID deliveryId) {
        DeliveryResponse existing = deliveries.get(deliveryId);
        ensureCanOperate(existing);
        return deliveries.resendCodOtp(deliveryId);
    }

    @GetMapping("/{deliveryId}/otp/status")
    public OtpStatusResponse otpStatus(@PathVariable UUID deliveryId) {
        ensureCanView(deliveries.get(deliveryId));
        return deliveries.otpStatus(deliveryId);
    }

    @PostMapping("/{deliveryId}/otp/store-code")
    public DeliveryResponse issueStoreOtp(@PathVariable UUID deliveryId) {
        requireAdminOrManager();
        return deliveries.issueOtpForStore(deliveryId, CurrentUser.id());
    }

    @PostMapping("/{deliveryId}/fail")
    public DeliveryResponse fail(
            @PathVariable UUID deliveryId,
            @Valid @RequestBody(required = false) FailDeliveryRequest request
    ) {
        DeliveryResponse existing = deliveries.get(deliveryId);
        ensureCanOperate(existing);
        return deliveries.fail(deliveryId, request == null ? null : request.reason());
    }

    private UUID scopeDriverFilter(UUID requestedDriverUserId) {
        if (isAdminOrManager()) {
            return requestedDriverUserId;
        }
        return CurrentUser.id();
    }

    private void ensureCanView(DeliveryResponse delivery) {
        if (isAdminOrManager()) {
            return;
        }
        if (delivery.driverUserId() == null || !delivery.driverUserId().equals(CurrentUser.id())) {
            throw new BusinessException("FORBIDDEN", "That delivery is not assigned to you");
        }
    }

    private void ensureCanOperate(DeliveryResponse delivery) {
        ensureCanView(delivery);
    }

    private void requireAdminOrManager() {
        if (!isAdminOrManager()) {
            throw new BusinessException("FORBIDDEN", "Only store owners can manage the delivery queue");
        }
    }

    private boolean isAdminOrManager() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String value = authority.getAuthority();
            if ("ROLE_ADMIN".equals(value) || "DELIVERY_MANAGE".equals(value)) {
                return true;
            }
        }
        return false;
    }
}
