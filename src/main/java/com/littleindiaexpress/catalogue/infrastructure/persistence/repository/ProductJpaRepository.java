package com.littleindiaexpress.catalogue.infrastructure.persistence.repository;

import com.littleindiaexpress.catalogue.domain.model.ProductStatus;
import com.littleindiaexpress.catalogue.infrastructure.persistence.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {

    List<ProductEntity> findAllByOrderByNameAsc();

    List<ProductEntity> findByStatusOrderByNameAsc(ProductStatus status);

    List<ProductEntity> findByStatusAndCategoryIdOrderByNameAsc(ProductStatus status, UUID categoryId);

    Optional<ProductEntity> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
