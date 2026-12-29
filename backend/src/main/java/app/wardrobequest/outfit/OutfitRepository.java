package app.wardrobequest.outfit;

import app.wardrobequest.generation.ClothingCategory;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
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

    /** @return false when the user has no such outfit */
    boolean delete(final UUID ownerId, final UUID id) {
        return jdbc.sql("DELETE FROM outfit WHERE id = ? AND owner_id = ?")
                .param(id)
                .param(ownerId)
                .update() == 1;
    }

    /** Newest first. */
    List<SavedOutfit> findAll(final UUID ownerId) {
        final var rows = jdbc.sql("""
                        SELECT o.id, o.created_at, i.id AS item_id, i.category
                        FROM outfit o
                        JOIN outfit_item oi ON oi.outfit_id = o.id
                        LEFT JOIN clothing_item i ON i.id = oi.item_id
                        WHERE o.owner_id = ?
                        ORDER BY o.created_at DESC, o.id, i.category
                        """)
                .param(ownerId)
                .query((row, number) -> row(row))
                .list();
        return rows.stream()
                .collect(Collectors.groupingBy(Row::outfitId, LinkedHashMap::new, Collectors.toList()))
                .values()
                .stream()
                .map(OutfitRepository::outfit)
                .toList();
    }

    private static SavedOutfit outfit(final List<Row> rows) {
        final var pieces = rows.stream().map(Row::piece).filter(Objects::nonNull).toList();
        return new SavedOutfit(rows.getFirst().outfitId(), rows.getFirst().createdAt(), pieces,
                pieces.size() == rows.size());
    }

    /** The piece is null when its item has been deleted. */
    private static Row row(final ResultSet row) throws SQLException {
        final var itemId = row.getObject("item_id", UUID.class);
        final var piece = itemId == null ? null
                : new Outfit.Piece(itemId, ClothingCategory.valueOf(row.getString("category")));
        return new Row(row.getObject("id", UUID.class),
                row.getObject("created_at", OffsetDateTime.class).toInstant(), piece);
    }

    private record Row(UUID outfitId, Instant createdAt, Outfit.Piece piece) {
    }
}
