package com.littleindiaexpress.catalogue.domain;

import com.littleindiaexpress.catalogue.infrastructure.image.ProductPhotoProcessor;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class ProductPhotoProcessorTest {

    @Test
    void largePhotosAreCompressedIntoDisplayAndThumbnailJpegs() throws Exception {
        BufferedImage source = new BufferedImage(1800, 1400, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = source.createGraphics();
        graphics.setColor(new Color(180, 70, 40));
        graphics.fillRect(0, 0, 1800, 1400);
        graphics.setColor(Color.WHITE);
        graphics.fillOval(200, 180, 900, 700);
        graphics.dispose();
        ByteArrayOutputStream original = new ByteArrayOutputStream();
        ImageIO.write(source, "png", original);

        ProductPhotoProcessor.ProcessedPhoto processed = ProductPhotoProcessor.process(original.toByteArray());

        assertThat(processed.contentType()).isEqualTo("image/jpeg");
        assertThat(processed.thumbnailContentType()).isEqualTo("image/jpeg");
        assertThat(processed.image().length).isLessThanOrEqualTo(ProductPhotoProcessor.DISPLAY_TARGET_BYTES);
        assertThat(processed.thumbnail().length).isLessThanOrEqualTo(ProductPhotoProcessor.THUMB_TARGET_BYTES);
        assertThat(processed.image()[0]).isEqualTo((byte) 0xFF);
        assertThat(processed.thumbnail().length).isLessThan(processed.image().length);
    }
}
