package app.wardrobequest.tagging;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class TagRepository {

    private final JdbcClient jdbc;

    TagRepository(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void save(final UUID itemId, final ItemTags tags, final String embedding, final String embeddingModel) {
        jdbc.sql("""
                        UPDATE clothing_item SET type = ?, colors = ?, material = ?, pattern = ?, seasons = ?,
                            weather = ?, style = ?, formality = ?, description = ?, embedding = ?::vector,
                            embedding_model = ?
                        WHERE id = ?
                        """)
                .param(tags.type())
                .param(names(tags.colors()))
                .param(tags.material())
                .param(tags.pattern())
                .param(names(tags.seasons()))
                .param(names(tags.weather()))
                .param(tags.style())
                .param(tags.formality().name())
                .param(tags.description())
                .param(embedding)
                .param(embeddingModel)
                .param(itemId)
                .update();
    }

    boolean ownsItem(final UUID ownerId, final UUID itemId) {
        return jdbc.sql("SELECT count(*) FROM clothing_item WHERE owner_id = ? AND id = ?")
                .param(ownerId)
                .param(itemId)
                .query(Integer.class)
                .single() > 0;
    }

    /** Empty when the owner has no such item, or it has no tags. */
    Optional<ItemTags> find(final UUID ownerId, final UUID itemId) {
        return jdbc.sql("""
                        SELECT type, colors, material, pattern, seasons, weather, style, formality, description
                        FROM clothing_item WHERE owner_id = ? AND id = ? AND type IS NOT NULL
                        """)
                .param(ownerId)
                .param(itemId)
                .query((row, number) -> tags(row))
                .optional();
    }

    /**
     * Writes the user's tags and drops the embedding if the description changed.
     *
     * @return whether the item now needs an embedding
     */
    boolean update(final UUID ownerId, final UUID itemId, final ItemTags tags) {
        return jdbc.sql("""
                        UPDATE clothing_item SET type = ?, colors = ?, material = ?, pattern = ?, seasons = ?,
                            weather = ?, style = ?, formality = ?,
                            embedding = CASE WHEN description IS NOT DISTINCT FROM ? THEN embedding END,
                            description = ?
                        WHERE owner_id = ? AND id = ?
                        RETURNING embedding IS NULL
                        """)
                .param(tags.type())
                .param(names(tags.colors()))
                .param(tags.material())
                .param(tags.pattern())
                .param(names(tags.seasons()))
                .param(names(tags.weather()))
                .param(tags.style())
                .param(tags.formality().name())
                .param(tags.description())
                .param(tags.description())
                .param(ownerId)
                .param(itemId)
                .query(Boolean.class)
                .single();
    }

    /** Does nothing if the description has changed again in the meantime. */
    void saveEmbedding(final UUID itemId, final String description, final String embedding, final String model) {
        jdbc.sql("UPDATE clothing_item SET embedding = ?::vector, embedding_model = ? WHERE id = ? AND description = ?")
                .param(embedding)
                .param(model)
                .param(itemId)
                .param(description)
                .update();
    }

    private static ItemTags tags(final ResultSet row) throws SQLException {
        return new ItemTags(row.getString("type"), values(row, "colors", ItemTags.Color::valueOf),
                row.getString("material"), row.getString("pattern"),
                values(row, "seasons", ItemTags.Season::valueOf), values(row, "weather", ItemTags.Weather::valueOf),
                row.getString("style"), ItemTags.Formality.valueOf(row.getString("formality")),
                row.getString("description"));
    }

    private static <T> List<T> values(final ResultSet row, final String column, final Function<String, T> parse)
            throws SQLException {
        return Arrays.stream((String[]) row.getArray(column).getArray()).map(parse).toList();
    }

    private static String[] names(final List<? extends Enum<?>> values) {
        return values.stream().map(Enum::name).distinct().toArray(String[]::new);
    }
}
