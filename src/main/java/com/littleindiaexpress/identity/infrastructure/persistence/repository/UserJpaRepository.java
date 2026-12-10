package com.littleindiaexpress.identity.infrastructure.persistence.repository;

import com.littleindiaexpress.identity.infrastructure.persistence.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    List<UserEntity> findAllByOrderByEmailAsc();

    @Query("""
            select role.name
              from UserRoleEntity membership, RoleEntity role
             where membership.userId = :userId
               and membership.roleId = role.id
            """)
    List<String> findRoleNames(@Param("userId") UUID userId);

    @Query(value = """
            select distinct p.name
              from identity.user_roles ur
              join identity.role_permissions rp on rp.role_id = ur.role_id
              join identity.permissions p on p.id = rp.permission_id
             where ur.user_id = :userId
             order by p.name
            """, nativeQuery = true)
    List<String> findPermissionNames(@Param("userId") UUID userId);
}

