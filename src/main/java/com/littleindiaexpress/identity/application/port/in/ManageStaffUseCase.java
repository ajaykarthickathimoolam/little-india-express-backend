package com.littleindiaexpress.identity.application.port.in;

import com.littleindiaexpress.identity.application.dto.RoleResponse;
import com.littleindiaexpress.identity.application.dto.StaffUserResponse;

import java.util.List;
import java.util.UUID;

public interface ManageStaffUseCase {

    List<StaffUserResponse> listUsers();

    List<RoleResponse> listRoles();

    StaffUserResponse createUser(String email, String password, String roleName, UUID actorUserId);

    StaffUserResponse assignRole(UUID userId, String roleName, UUID actorUserId);

    StaffUserResponse revokeRole(UUID userId, String roleName, UUID actorUserId);
}
