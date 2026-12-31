package com.littleindiaexpress.catalogue.infrastructure.persistence.adapter;

import com.littleindiaexpress.catalogue.application.port.out.ProductImageRepository;
import com.littleindiaexpress.catalogue.domain.model.ProductImage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcProductImageRepository implements ProductImageRepository {

    private final JdbcTemplate jdbc;

    public JdbcProductImageRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void replace(ProductImage image, Instant createdAt) {
        jdbc.update("DELETE FROM catalogue.product_images WHERE product_id = ?", image.productId());
        jdbc.update("""
                INSERT INTO catalogue.product_images (
                    id, product_id, content_type, image, thumbnail, thumbnail_content_type, created_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                image.id(),
                image.productId(),
                image.contentType(),
                image.image(),
                image.thumbnail(),
                image.thumbnailContentType(),
                Timestamp.from(createdAt)
        );
    }

    @Override
    public Optional<ProductImage> findById(UUID imageId) {
        return jdbc.query(
                """
                SELECT id, product_id, content_type, image, thumbnail_content_type, thumbnail
                FROM catalogue.product_images WHERE id = ?
                """,
                (rs, row) -> map(rs, false),
                imageId
        ).stream().findFirst();
    }

    @Override
    public Optional<ProductImage> findThumbnailById(UUID imageId) {
        return jdbc.query(
                """
                SELECT id, product_id, content_type, image, thumbnail_content_type, thumbnail
                FROM catalogue.product_images WHERE id = ?
                """,
                (rs, row) -> map(rs, true),
                imageId
        ).stream().findFirst();
    }

    private static ProductImage map(ResultSet rs, boolean thumbnailOnly) throws SQLException {
        byte[] image = rs.getBytes("image");
        byte[] thumbnail = rs.getBytes("thumbnail");
        String thumbnailType = rs.getString("thumbnail_content_type");
        if (thumbnailOnly) {
            byte[] served = thumbnail == null || thumbnail.length == 0 ? image : thumbnail;
            String servedType = thumbnail == null || thumbnail.length == 0
                    ? rs.getString("content_type")
                    : (thumbnailType == null ? rs.getString("content_type") : thumbnailType);
            return new ProductImage(
                    rs.getObject("id", UUID.class),
                    rs.getObject("product_id", UUID.class),
                    servedType,
                    served,
                    servedType,
                    served
            );
        }
        return new ProductImage(
                rs.getObject("id", UUID.class),
                rs.getObject("product_id", UUID.class),
                rs.getString("content_type"),
                image,
                thumbnailType,
                thumbnail
        );
    }
}
