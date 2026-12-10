package com.littleindiaexpress.catalogue.infrastructure.persistence.repository;

import com.littleindiaexpress.catalogue.infrastructure.persistence.entity.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryJpaRepository extends JpaRepository<CategoryEntity, UUID> {

    Optional<CategoryEntity> findBySlug(String slug);

    List<CategoryEntity> findAllByOrderByNameAsc();
}
