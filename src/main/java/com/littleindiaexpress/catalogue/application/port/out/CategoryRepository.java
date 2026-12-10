package com.littleindiaexpress.catalogue.application.port.out;

import com.littleindiaexpress.catalogue.domain.model.Category;
import com.littleindiaexpress.catalogue.domain.model.Slug;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository {

    void save(Category category);

    Optional<Category> findById(UUID id);

    Optional<Category> findBySlug(Slug slug);

    List<Category> findAll();
}
