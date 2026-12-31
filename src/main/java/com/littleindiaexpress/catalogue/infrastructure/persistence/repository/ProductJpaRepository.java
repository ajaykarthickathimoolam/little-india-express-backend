package com.littleindiaexpress.catalogue.infrastructure.persistence.repository;

import com.littleindiaexpress.catalogue.domain.model.ProductStatus;
import com.littleindiaexpress.catalogue.infrastructure.persistence.entity.ProductEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {

    List<ProductEntity> findAllByOrderByNameAsc();

    List<ProductEntity> findByStatusOrderByNameAsc(ProductStatus status);

    List<ProductEntity> findByStatusAndCategoryIdOrderByNameAsc(ProductStatus status, UUID categoryId);

    Page<ProductEntity> findByStatus(ProductStatus status, Pageable pageable);

    Page<ProductEntity> findByStatusAndCategoryId(ProductStatus status, UUID categoryId, Pageable pageable);

    long countByStatus(ProductStatus status);

    long countByStatusAndCategoryId(ProductStatus status, UUID categoryId);

    @Query("select p.categoryId, count(p) from ProductEntity p where p.status = :status group by p.categoryId")
    List<Object[]> countByStatusGroupedByCategory(ProductStatus status);

    @Query("select p.name from ProductEntity p where p.status = :status order by p.name")
    List<String> findNamesByStatus(ProductStatus status);

    Optional<ProductEntity> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
