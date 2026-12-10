package com.littleindiaexpress.identity.application.port.out;

import com.littleindiaexpress.identity.application.dto.RoleResponse;
import com.littleindiaexpress.identity.application.dto.StaffUserResponse;
import com.littleindiaexpress.identity.domain.model.UserAccount;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    Optional<UserAccount> findByEmail(String email);

    Optional<UserAccount> findById(UUID id);

    void save(UserAccount user);

    void assignRole(UUID userId, String roleName);

    void revokeRole(UUID userId, String roleName);

    boolean hasRole(UUID userId, String roleName);

    long countUsersWithRole(String roleName);

    List<String> rolesFor(UUID userId);

    List<String> permissionsFor(UUID userId);

    List<StaffUserResponse> listStaffUsers();

    List<RoleResponse> listRoles();
}
