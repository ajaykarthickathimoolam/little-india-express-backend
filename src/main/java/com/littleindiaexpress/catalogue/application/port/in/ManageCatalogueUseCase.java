package com.littleindiaexpress.catalogue.application.port.in;

import com.littleindiaexpress.catalogue.application.command.AddVariantCommand;
import com.littleindiaexpress.catalogue.application.command.CreateCategoryCommand;
import com.littleindiaexpress.catalogue.application.command.CreateProductCommand;
import com.littleindiaexpress.catalogue.application.dto.CategoryResponse;
import com.littleindiaexpress.catalogue.application.dto.ProductResponse;

import java.util.List;
import java.util.UUID;

public interface ManageCatalogueUseCase {

    CategoryResponse createCategory(CreateCategoryCommand command);

    ProductResponse createProduct(CreateProductCommand command);

    ProductResponse addVariant(UUID productId, AddVariantCommand command);

    ProductResponse publish(UUID productId);

    ProductResponse archive(UUID productId);

    ProductResponse uploadImage(UUID productId, byte[] image);

    List<ProductResponse> allProducts();
}
