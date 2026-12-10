package com.littleindiaexpress.identity.infrastructure.persistence.adapter;

import com.littleindiaexpress.identity.application.dto.RoleResponse;
import com.littleindiaexpress.identity.application.dto.StaffUserResponse;
import com.littleindiaexpress.identity.application.port.out.RefreshTokenRepository;
import com.littleindiaexpress.identity.application.port.out.UserRepository;
import com.littleindiaexpress.identity.domain.model.RefreshToken;
import com.littleindiaexpress.identity.domain.model.UserAccount;
import com.littleindiaexpress.identity.infrastructure.persistence.entity.RefreshTokenEntity;
import com.littleindiaexpress.identity.infrastructure.persistence.entity.RoleEntity;
import com.littleindiaexpress.identity.infrastructure.persistence.entity.UserEntity;
import com.littleindiaexpress.identity.infrastructure.persistence.entity.UserRoleEntity;
import com.littleindiaexpress.identity.infrastructure.persistence.repository.RefreshTokenJpaRepository;
import com.littleindiaexpress.identity.infrastructure.persistence.repository.RoleJpaRepository;
import com.littleindiaexpress.identity.infrastructure.persistence.repository.UserJpaRepository;
import com.littleindiaexpress.identity.infrastructure.persistence.repository.UserRoleJpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class IdentityPersistenceAdapter implements UserRepository, RefreshTokenRepository {

    private final UserJpaRepository users;
    private final RoleJpaRepository roles;
    private final UserRoleJpaRepository memberships;
    private final RefreshTokenJpaRepository refreshTokens;
    private final Clock clock;

    public IdentityPersistenceAdapter(
            UserJpaRepository users,
            RoleJpaRepository roles,
            UserRoleJpaRepository memberships,
            RefreshTokenJpaRepository refreshTokens,
            Clock clock
    ) {
        this.users = users;
        this.roles = roles;
        this.memberships = memberships;
        this.refreshTokens = refreshTokens;
        this.clock = clock;
    }

    @Override
    public Optional<UserAccount> findByEmail(String email) {
        return users.findByEmail(email).map(this::toDomain);
    }

    @Override
    public Optional<UserAccount> findById(UUID id) {
        return users.findById(id).map(this::toDomain);
    }

    @Override
    public void save(UserAccount user) {
        users.save(new UserEntity(user.id(), user.email(), user.passwordHash(), clock.instant()));
    }

    @Override
    public void assignRole(UUID userId, String roleName) {
        RoleEntity role = requireRole(roleName);
        if (memberships.existsById(new UserRoleEntity.UserRoleId(userId, role.getId()))) {
            return;
        }
        memberships.save(new UserRoleEntity(userId, role.getId()));
    }

    @Override
    public void revokeRole(UUID userId, String roleName) {
        RoleEntity role = requireRole(roleName);
        memberships.deleteById(new UserRoleEntity.UserRoleId(userId, role.getId()));
    }

    @Override
    public boolean hasRole(UUID userId, String roleName) {
        return rolesFor(userId).stream().anyMatch(name -> name.equalsIgnoreCase(roleName));
    }

    @Override
    public long countUsersWithRole(String roleName) {
        RoleEntity role = requireRole(roleName);
        return memberships.countByRoleId(role.getId());
    }

    @Override
    public List<String> rolesFor(UUID userId) {
        return users.findRoleNames(userId);
    }

    @Override
    public List<String> permissionsFor(UUID userId) {
        return users.findPermissionNames(userId);
    }

    @Override
    public List<StaffUserResponse> listStaffUsers() {
        return users.findAllByOrderByEmailAsc().stream()
                .map(entity -> new StaffUserResponse(
                        entity.getId(),
                        entity.getEmail(),
                        entity.getStatus(),
                        entity.getCreatedAt(),
                        users.findRoleNames(entity.getId())
                ))
                .filter(user -> user.roles().stream().anyMatch(IdentityPersistenceAdapter::isStaffRole))
                .toList();
    }

    @Override
    public List<RoleResponse> listRoles() {
        return roles.findAllByOrderByNameAsc().stream()
                .filter(role -> isStaffRole(role.getName()))
                .map(role -> new RoleResponse(role.getId(), role.getName()))
                .toList();
    }

    private static boolean isStaffRole(String roleName) {
        return "ADMIN".equalsIgnoreCase(roleName) || "DELIVERY".equalsIgnoreCase(roleName);
    }

    @Override
    public void save(RefreshToken token) {
        refreshTokens.save(new RefreshTokenEntity(
                token.id(),
                token.userId(),
                token.tokenHash(),
                token.expiresAt(),
                clock.instant()
        ));
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
        return refreshTokens.findByTokenHash(tokenHash).map(entity -> new RefreshToken(
                entity.getId(),
                entity.getUserId(),
                entity.getTokenHash(),
                entity.getExpiresAt(),
                entity.getRevokedAt()
        ));
    }

    @Override
    public void revoke(UUID id, Instant revokedAt) {
        RefreshTokenEntity entity = refreshTokens.findById(id)
                .orElseThrow(() -> new IllegalStateException("Refresh token " + id + " was not found"));
        entity.revoke(revokedAt);
        refreshTokens.save(entity);
    }

    private RoleEntity requireRole(String roleName) {
        return roles.findByName(roleName.trim().toUpperCase())
                .orElseThrow(() -> new IllegalStateException("Role " + roleName + " is not seeded"));
    }

    private UserAccount toDomain(UserEntity entity) {
        return new UserAccount(entity.getId(), entity.getEmail(), entity.getPasswordHash());
    }
}
