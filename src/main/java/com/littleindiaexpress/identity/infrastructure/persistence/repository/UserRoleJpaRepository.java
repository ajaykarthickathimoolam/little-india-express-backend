package com.littleindiaexpress.identity.infrastructure.persistence.repository;

import com.littleindiaexpress.identity.infrastructure.persistence.entity.UserRoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserRoleJpaRepository extends JpaRepository<UserRoleEntity, UserRoleEntity.UserRoleId> {

    long countByRoleId(UUID roleId);
}
