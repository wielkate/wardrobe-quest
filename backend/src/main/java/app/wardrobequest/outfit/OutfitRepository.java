package app.wardrobequest.outfit;

import app.wardrobequest.generation.ClothingCategory;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class OutfitRepository {

    private final JdbcClient jdbc;

    OutfitRepository(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public UUID insert(final UUID ownerId, final List<UUID> itemIds) {
        final var id = jdbc.sql("INSERT INTO outfit (owner_id) VALUES (?) RETURNING id")
                .param(ownerId)
                .query(UUID.class)
                .single();
        itemIds.forEach(itemId -> jdbc.sql("INSERT INTO outfit_item (outfit_id, item_id) VALUES (?, ?)")
                .param(id)
                .param(itemId)
                .update());
        return id;
    }

    /** Newest first. An outfit whose items have all been deleted is left out. */
    List<SavedOutfit> findAll(final UUID ownerId) {
        final var rows = jdbc.sql("""
                        SELECT o.id, o.created_at, i.id AS item_id, i.category
                        FROM outfit o
                        JOIN outfit_item oi ON oi.outfit_id = o.id
                        JOIN clothing_item i ON i.id = oi.item_id
                        WHERE o.owner_id = ?
                        ORDER BY o.created_at DESC, o.id, i.category
                        """)
                .param(ownerId)
                .query((row, number) -> row(row))
                .list();
        final var outfits = new LinkedHashMap<UUID, SavedOutfit>();
        rows.forEach(row -> outfits
                .computeIfAbsent(row.outfitId(), id -> new SavedOutfit(id, row.createdAt(), new ArrayList<>()))
                .items()
                .add(row.piece()));
        return List.copyOf(outfits.values());
    }

    private static Row row(final ResultSet row) throws SQLException {
        final var piece = new Outfit.Piece(row.getObject("item_id", UUID.class),
                ClothingCategory.valueOf(row.getString("category")));
        return new Row(row.getObject("id", UUID.class),
                row.getObject("created_at", OffsetDateTime.class).toInstant(), piece);
    }

    private record Row(UUID outfitId, Instant createdAt, Outfit.Piece piece) {
    }
}
