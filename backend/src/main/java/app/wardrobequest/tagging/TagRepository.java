package app.wardrobequest.tagging;

import java.util.List;
import java.util.UUID;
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

    private static String[] names(final List<? extends Enum<?>> values) {
        return values.stream().map(Enum::name).distinct().toArray(String[]::new);
    }
}
