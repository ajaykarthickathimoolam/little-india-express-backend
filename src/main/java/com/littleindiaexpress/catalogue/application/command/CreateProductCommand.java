package com.littleindiaexpress.catalogue.application.command;

import java.util.UUID;

public record CreateProductCommand(UUID categoryId, String name, String description, String imageUrl) {
}
