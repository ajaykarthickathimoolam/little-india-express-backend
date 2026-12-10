package com.littleindiaexpress.catalogue.domain.model;

import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;

import java.text.Normalizer;

public record Slug(String value) {

    public Slug {
        if (value == null || !value.matches("^[a-z0-9]+(-[a-z0-9]+)*$")) {
            throw new InvalidCatalogueStateException("A name must contain letters or digits");
        }
    }

    public static Slug from(String text) {
        if (text == null) {
            throw new InvalidCatalogueStateException("A name must contain letters or digits");
        }
        String ascii = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-+)|(-+$)", "");
        return new Slug(slug);
    }
}
