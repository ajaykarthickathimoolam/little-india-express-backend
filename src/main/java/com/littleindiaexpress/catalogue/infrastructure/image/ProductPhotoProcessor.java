package com.littleindiaexpress.catalogue.infrastructure.image;

import com.littleindiaexpress.catalogue.domain.exception.InvalidCatalogueStateException;
import com.littleindiaexpress.catalogue.domain.model.ProductImage;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.UUID;

public final class ProductPhotoProcessor {

    public static final int DISPLAY_MAX_SIDE = 1200;
    public static final int THUMB_MAX_SIDE = 400;
    public static final int DISPLAY_TARGET_BYTES = 200 * 1024;
    public static final int THUMB_TARGET_BYTES = 80 * 1024;

    private ProductPhotoProcessor() {
    }

    public record ProcessedPhoto(String contentType, byte[] image, String thumbnailContentType, byte[] thumbnail) {
    }

    public static ProcessedPhoto process(byte[] original) {
        ProductImage.upload(UUID.randomUUID(), UUID.randomUUID(), original);
        BufferedImage decoded = read(original);
        byte[] display = encodeWithinBudget(decoded, DISPLAY_MAX_SIDE, DISPLAY_TARGET_BYTES, 0.82f);
        byte[] thumbnail = encodeWithinBudget(decoded, THUMB_MAX_SIDE, THUMB_TARGET_BYTES, 0.74f);
        return new ProcessedPhoto("image/jpeg", display, "image/jpeg", thumbnail);
    }

    private static BufferedImage read(byte[] original) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(original));
            if (image == null) {
                throw new InvalidCatalogueStateException("Product photo could not be read");
            }
            return image;
        } catch (IOException exception) {
            throw new InvalidCatalogueStateException("Product photo could not be read");
        }
    }

    private static byte[] encodeWithinBudget(BufferedImage source, int maxSide, int targetBytes, float startQuality) {
        int side = maxSide;
        byte[] encoded = encodeJpeg(scale(source, side), startQuality);
        float quality = startQuality;
        while (encoded.length > targetBytes && quality > 0.52f) {
            quality -= 0.08f;
            encoded = encodeJpeg(scale(source, side), quality);
        }
        while (encoded.length > targetBytes && side > 240) {
            side = Math.max(240, (int) Math.round(side * 0.85));
            encoded = encodeJpeg(scale(source, side), Math.max(quality, 0.6f));
        }
        return encoded;
    }

    private static BufferedImage scale(BufferedImage source, int maxSide) {
        int width = source.getWidth();
        int height = source.getHeight();
        int longest = Math.max(width, height);
        int targetWidth = width;
        int targetHeight = height;
        if (longest > maxSide) {
            double scale = maxSide / (double) longest;
            targetWidth = Math.max(1, (int) Math.round(width * scale));
            targetHeight = Math.max(1, (int) Math.round(height * scale));
        }
        BufferedImage scaled = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scaled.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, targetWidth, targetHeight);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        graphics.dispose();
        return scaled;
    }

    private static byte[] encodeJpeg(BufferedImage image, float quality) {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new InvalidCatalogueStateException("Product photo could not be stored");
        }
        ImageWriter writer = writers.next();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream();
             ImageOutputStream stream = ImageIO.createImageOutputStream(output)) {
            writer.setOutput(stream);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(Math.clamp(quality, 0.4f, 0.95f));
            }
            writer.write(null, new IIOImage(image, null, null), param);
            stream.flush();
            return output.toByteArray();
        } catch (IOException exception) {
            throw new InvalidCatalogueStateException("Product photo could not be stored");
        } finally {
            writer.dispose();
        }
    }
}
