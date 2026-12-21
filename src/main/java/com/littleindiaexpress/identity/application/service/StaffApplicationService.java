package com.littleindiaexpress.identity.application.service;

import com.littleindiaexpress.identity.application.port.in.DeliveryDriverSummary;
import com.littleindiaexpress.identity.application.dto.RoleResponse;
import com.littleindiaexpress.identity.application.dto.StaffUserResponse;
import com.littleindiaexpress.identity.application.port.in.FindDeliveryDriversUseCase;
import com.littleindiaexpress.identity.application.port.in.ManageStaffUseCase;
import com.littleindiaexpress.identity.application.port.out.PasswordHasher;
import com.littleindiaexpress.identity.application.port.out.UserRepository;
import com.littleindiaexpress.identity.domain.event.StaffRoleAssigned;
import com.littleindiaexpress.identity.domain.event.StaffRoleRevoked;
import com.littleindiaexpress.identity.domain.exception.EmailAlreadyRegisteredException;
import com.littleindiaexpress.identity.domain.model.EmailAddress;
import com.littleindiaexpress.identity.domain.model.UserAccount;
import com.littleindiaexpress.identity.domain.policy.PasswordPolicy;
import com.littleindiaexpress.shared.application.event.OutboxWriter;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import com.littleindiaexpress.shared.kernel.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class StaffApplicationService implements ManageStaffUseCase, FindDeliveryDriversUseCase {

    private static final String ADMIN = "ADMIN";
    private static final String DELIVERY = "DELIVERY";
    private static final Set<String> CREATABLE_ROLES = Set.of("ADMIN", "DELIVERY");

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final PasswordPolicy passwordPolicy = new PasswordPolicy();
    private final OutboxWriter outboxWriter;
    private final Clock clock;

    public StaffApplicationService(
            UserRepository users,
            PasswordHasher passwordHasher,
            OutboxWriter outboxWriter,
            Clock clock
    ) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.outboxWriter = outboxWriter;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffUserResponse> listUsers() {
        return users.listStaffUsers();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return users.listRoles();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryDriverSummary> listDrivers() {
        return users.listStaffUsers().stream()
                .filter(user -> user.roles().stream().anyMatch(role -> DELIVERY.equalsIgnoreCase(role)))
                .filter(user -> "ACTIVE".equalsIgnoreCase(user.status()))
                .map(this::toDriver)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryDriverSummary requireDriver(UUID userId) {
        return listDrivers().stream()
                .filter(driver -> driver.userId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "INVALID_DRIVER",
                        "Choose an active delivery staff account"
                ));
    }

    private DeliveryDriverSummary toDriver(StaffUserResponse user) {
        return new DeliveryDriverSummary(user.userId(), user.email(), displayName(user.email()));
    }

    private static String displayName(String email) {
        if (email == null || email.isBlank()) {
            return "Driver";
        }
        String local = email.split("@", 2)[0].replace('.', ' ').replace('_', ' ').trim();
        if (local.isBlank()) {
            return email;
        }
        return local.substring(0, 1).toUpperCase(Locale.ROOT) + local.substring(1);
    }

    @Override
    @Transactional
    public StaffUserResponse createUser(String email, String password, String roleName, UUID actorUserId) {
        passwordPolicy.check(password);
        String role = normalizeCreatableRole(roleName);
        EmailAddress address = EmailAddress.of(email);
        if (users.findByEmail(address.value()).isPresent()) {
            throw new EmailAlreadyRegisteredException(address.value());
        }
        UserAccount user = UserAccount.register(UUID.randomUUID(), address, passwordHasher.hash(password));
        users.save(user);
        users.assignRole(user.id(), role);
        outboxWriter.append(
                StaffRoleAssigned.of(user.id(), user.email(), role, actorUserId, clock.instant()),
                "User",
                user.id().toString()
        );
        return toResponse(user.id());
    }

    @Override
    @Transactional
    public StaffUserResponse assignRole(UUID userId, String roleName, UUID actorUserId) {
        UserAccount user = requireUser(userId);
        String role = normalizeRole(roleName);
        boolean already = users.hasRole(userId, role);
        if (!already) {
            users.assignRole(userId, role);
            outboxWriter.append(
                    StaffRoleAssigned.of(user.id(), user.email(), role, actorUserId, clock.instant()),
                    "User",
                    user.id().toString()
            );
        }
        return toResponse(userId);
    }

    @Override
    @Transactional
    public StaffUserResponse revokeRole(UUID userId, String roleName, UUID actorUserId) {
        UserAccount user = requireUser(userId);
        String role = normalizeRole(roleName);
        if (!users.hasRole(userId, role)) {
            return toResponse(userId);
        }
        if (ADMIN.equals(role) && users.countUsersWithRole(ADMIN) <= 1) {
            throw new BusinessException("LAST_ADMIN", "Cannot revoke ADMIN from the last administrator");
        }
        users.revokeRole(userId, role);
        outboxWriter.append(
                StaffRoleRevoked.of(user.id(), user.email(), role, actorUserId, clock.instant()),
                "User",
                user.id().toString()
        );
        return toResponse(userId);
    }

    private UserAccount requireUser(UUID userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User " + userId + " was not found"));
    }

    private StaffUserResponse toResponse(UUID userId) {
        return users.listStaffUsers().stream()
                .filter(user -> user.userId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("User " + userId + " was not found"));
    }

    private static String normalizeRole(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            throw new BusinessException("INVALID_ROLE", "Role name is required");
        }
        return roleName.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeCreatableRole(String roleName) {
        String role = normalizeRole(roleName);
        if (!CREATABLE_ROLES.contains(role)) {
            throw new BusinessException("INVALID_ROLE", "Staff users can only be created with ADMIN or DELIVERY");
        }
        return role;
    }
}
