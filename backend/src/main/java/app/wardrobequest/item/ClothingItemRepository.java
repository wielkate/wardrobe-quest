package app.wardrobequest.item;

import app.wardrobequest.generation.ClothingCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Every query is limited to one owner, so one user can never reach another's items. */
@Repository
class ClothingItemRepository {

    private final JdbcClient jdbc;

    ClothingItemRepository(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    UUID insert(final UUID ownerId, final String fileKey, final String contentType, final ClothingCategory category) {
        return jdbc.sql("""
                        INSERT INTO clothing_item (owner_id, file_key, content_type, category)
                        VALUES (?, ?, ?, ?) RETURNING id
                        """)
                .param(ownerId)
                .param(fileKey)
                .param(contentType)
                .param(category.name())
                .query(UUID.class)
                .single();
    }

    List<ClothingItem> findAll(final UUID ownerId) {
        return jdbc.sql("""
                        SELECT id, file_key, content_type, category FROM clothing_item
                        WHERE owner_id = ? ORDER BY created_at DESC
                        """)
                .param(ownerId)
                .query(ClothingItem.class)
                .list();
    }

    Optional<ClothingItem> find(final UUID ownerId, final UUID id) {
        return jdbc.sql("SELECT id, file_key, content_type, category FROM clothing_item WHERE owner_id = ? AND id = ?")
                .param(ownerId)
                .param(id)
                .query(ClothingItem.class)
                .optional();
    }

    void delete(final UUID ownerId, final UUID id) {
        jdbc.sql("DELETE FROM clothing_item WHERE owner_id = ? AND id = ?")
                .param(ownerId)
                .param(id)
                .update();
    }
}
