package com.littleindiaexpress.pricing.infrastructure.persistence.adapter;

import com.littleindiaexpress.pricing.application.port.out.OfferRepository;
import com.littleindiaexpress.pricing.domain.model.OfferBanner;
import com.littleindiaexpress.pricing.domain.model.OfferCampaign;
import com.littleindiaexpress.pricing.domain.model.OfferItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcOfferRepository implements OfferRepository {

    private static final String SELECT_CAMPAIGN = """
            SELECT id, title, subtitle, starts_at, ends_at, enabled, banner_id, created_at, updated_at
              FROM pricing.offer_campaigns
            """;

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;

    public JdbcOfferRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.named = new NamedParameterJdbcTemplate(jdbc);
    }

    @Override
    public List<OfferCampaign> findAll() {
        return load(SELECT_CAMPAIGN + " ORDER BY starts_at DESC, created_at DESC");
    }

    @Override
    public List<OfferCampaign> findLive(Instant now) {
        Timestamp at = Timestamp.from(now);
        return load(SELECT_CAMPAIGN + " WHERE enabled AND starts_at <= ? AND ends_at > ? ORDER BY starts_at DESC, created_at DESC",
                at, at);
    }

    @Override
    public Map<UUID, Integer> findLiveDiscounts(Instant now) {
        Timestamp at = Timestamp.from(now);
        Map<UUID, Integer> discounts = new HashMap<>();
        jdbc.query("""
                SELECT item.product_id, item.discount_percent
                  FROM pricing.offer_items item
                  JOIN pricing.offer_campaigns campaign ON campaign.id = item.campaign_id
                 WHERE campaign.enabled AND campaign.starts_at <= ? AND campaign.ends_at > ?
                """, rs -> {
            discounts.merge(rs.getObject("product_id", UUID.class), rs.getInt("discount_percent"), Math::max);
        }, at, at);
        return discounts;
    }

    @Override
    public Optional<OfferCampaign> findById(UUID id) {
        return load(SELECT_CAMPAIGN + " WHERE id = ?", id).stream().findFirst();
    }

    @Override
    public void lockForWrite() {
        jdbc.execute("LOCK TABLE pricing.offer_campaigns IN SHARE ROW EXCLUSIVE MODE");
    }

    @Override
    public void save(OfferCampaign campaign, OfferBanner newBanner) {
        jdbc.update("""
                INSERT INTO pricing.offer_campaigns
                    (id, title, subtitle, starts_at, ends_at, enabled, banner_id, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET
                    title = EXCLUDED.title,
                    subtitle = EXCLUDED.subtitle,
                    starts_at = EXCLUDED.starts_at,
                    ends_at = EXCLUDED.ends_at,
                    enabled = EXCLUDED.enabled,
                    banner_id = EXCLUDED.banner_id,
                    updated_at = EXCLUDED.updated_at
                """,
                campaign.id(),
                campaign.title(),
                campaign.subtitle(),
                Timestamp.from(campaign.startsAt()),
                Timestamp.from(campaign.endsAt()),
                campaign.enabled(),
                campaign.bannerId(),
                Timestamp.from(campaign.createdAt()),
                Timestamp.from(campaign.updatedAt())
        );
        if (newBanner != null) {
            jdbc.update("DELETE FROM pricing.offer_banners WHERE campaign_id = ?", campaign.id());
            jdbc.update("""
                    INSERT INTO pricing.offer_banners (id, campaign_id, content_type, image, created_at)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    newBanner.id(),
                    campaign.id(),
                    newBanner.contentType(),
                    newBanner.image(),
                    Timestamp.from(campaign.updatedAt())
            );
        }
        jdbc.update("DELETE FROM pricing.offer_items WHERE campaign_id = ?", campaign.id());
        List<Object[]> rows = new ArrayList<>();
        for (int index = 0; index < campaign.items().size(); index++) {
            OfferItem item = campaign.items().get(index);
            rows.add(new Object[]{UUID.randomUUID(), campaign.id(), item.productId(), item.title(), item.discountPercent(), index});
        }
        jdbc.batchUpdate("""
                INSERT INTO pricing.offer_items (id, campaign_id, product_id, title, discount_percent, display_order)
                VALUES (?, ?, ?, ?, ?, ?)
                """, rows);
    }

    @Override
    public void delete(UUID id) {
        jdbc.update("DELETE FROM pricing.offer_campaigns WHERE id = ?", id);
    }

    @Override
    public Optional<OfferBanner> findBanner(UUID bannerId) {
        return jdbc.query("SELECT id, content_type, image FROM pricing.offer_banners WHERE id = ?",
                (rs, row) -> new OfferBanner(rs.getObject("id", UUID.class), rs.getString("content_type"), rs.getBytes("image")),
                bannerId).stream().findFirst();
    }

    private List<OfferCampaign> load(String sql, Object... args) {
        List<Row> rows = jdbc.query(sql, (rs, index) -> Row.of(rs), args);
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<OfferItem>> items = new HashMap<>();
        named.query("""
                SELECT campaign_id, product_id, title, discount_percent
                  FROM pricing.offer_items
                 WHERE campaign_id IN (:ids)
                 ORDER BY display_order
                """, Map.of("ids", rows.stream().map(Row::id).toList()), rs -> {
            items.computeIfAbsent(rs.getObject("campaign_id", UUID.class), key -> new ArrayList<>())
                    .add(new OfferItem(rs.getObject("product_id", UUID.class), rs.getString("title"), rs.getInt("discount_percent")));
        });
        return rows.stream().map(row -> row.toDomain(items.getOrDefault(row.id(), List.of()))).toList();
    }

    private record Row(UUID id, String title, String subtitle, Instant startsAt, Instant endsAt, boolean enabled,
                       UUID bannerId, Instant createdAt, Instant updatedAt) {

        static Row of(ResultSet rs) throws SQLException {
            return new Row(
                    rs.getObject("id", UUID.class),
                    rs.getString("title"),
                    rs.getString("subtitle"),
                    rs.getTimestamp("starts_at").toInstant(),
                    rs.getTimestamp("ends_at").toInstant(),
                    rs.getBoolean("enabled"),
                    rs.getObject("banner_id", UUID.class),
                    rs.getTimestamp("created_at").toInstant(),
                    rs.getTimestamp("updated_at").toInstant()
            );
        }

        OfferCampaign toDomain(List<OfferItem> items) {
            return new OfferCampaign(id, title, subtitle, startsAt, endsAt, enabled, bannerId, items, createdAt, updatedAt);
        }
    }
}
