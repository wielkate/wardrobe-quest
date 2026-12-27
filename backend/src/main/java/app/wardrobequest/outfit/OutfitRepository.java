package app.wardrobequest.outfit;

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
}
