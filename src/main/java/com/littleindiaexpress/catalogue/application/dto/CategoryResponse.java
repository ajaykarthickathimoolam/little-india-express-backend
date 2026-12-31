package com.littleindiaexpress.catalogue.application.dto;

import java.util.UUID;

public record CategoryResponse(UUID categoryId, String name, String slug, long productCount) {
}
