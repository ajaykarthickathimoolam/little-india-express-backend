package com.littleindiaexpress.identity.api.controller;

import com.littleindiaexpress.identity.api.request.ChangeRoleRequest;
import com.littleindiaexpress.identity.api.request.CreateStaffRequest;
import com.littleindiaexpress.identity.application.dto.RoleResponse;
import com.littleindiaexpress.identity.application.dto.StaffUserResponse;
import com.littleindiaexpress.identity.application.port.in.ManageStaffUseCase;
import com.littleindiaexpress.shared.infrastructure.web.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/staff")
public class AdminStaffController {

    private final ManageStaffUseCase staff;

    public AdminStaffController(ManageStaffUseCase staff) {
        this.staff = staff;
    }

    @GetMapping
    public List<StaffUserResponse> listUsers() {
        return staff.listUsers();
    }

    @GetMapping("/roles")
    public List<RoleResponse> listRoles() {
        return staff.listRoles();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffUserResponse create(@Valid @RequestBody CreateStaffRequest request) {
        return staff.createUser(request.email(), request.password(), request.roleName(), CurrentUser.id());
    }

    @PostMapping("/{userId}/roles")
    public StaffUserResponse assign(
            @PathVariable UUID userId,
            @Valid @RequestBody ChangeRoleRequest request
    ) {
        return staff.assignRole(userId, request.roleName(), CurrentUser.id());
    }

    @PostMapping("/{userId}/roles/revoke")
    public StaffUserResponse revoke(
            @PathVariable UUID userId,
            @Valid @RequestBody ChangeRoleRequest request
    ) {
        return staff.revokeRole(userId, request.roleName(), CurrentUser.id());
    }
}
