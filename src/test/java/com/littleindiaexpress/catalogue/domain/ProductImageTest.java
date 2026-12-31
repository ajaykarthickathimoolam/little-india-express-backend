package com.littleindiaexpress.catalogue.domain;

import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;
import com.littleindiaexpress.catalogue.domain.model.ProductImage;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductImageTest {

    @Test
    void photoTypeComesFromFileContent() {
        assertThat(ProductImage.upload(UUID.randomUUID(), UUID.randomUUID(),
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}).contentType())
                .isEqualTo("image/jpeg");
        assertThat(ProductImage.upload(UUID.randomUUID(), UUID.randomUUID(),
                "RIFF0000WEBP".getBytes(StandardCharsets.US_ASCII)).contentType())
                .isEqualTo("image/webp");
        assertThatThrownBy(() -> ProductImage.upload(UUID.randomUUID(), UUID.randomUUID(),
                "<svg/>".getBytes(StandardCharsets.US_ASCII)))
                .isInstanceOf(InvalidCatalogueStateException.class);
    }
}
