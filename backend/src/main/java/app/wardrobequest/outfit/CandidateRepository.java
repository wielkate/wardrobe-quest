package app.wardrobequest.outfit;

import app.wardrobequest.generation.ClothingCategory;
import app.wardrobequest.tagging.Season;
import app.wardrobequest.tagging.Weather;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads one owner's items with their tags. */
@Repository
class CandidateRepository {

    private final JdbcClient jdbc;

    CandidateRepository(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<Candidate> findAll(final UUID ownerId) {
        return jdbc.sql("""
                        SELECT id, category, seasons, weather, type, colors, formality, description
                        FROM clothing_item WHERE owner_id = ? ORDER BY created_at DESC
                        """)
                .param(ownerId)
                .query((row, number) -> candidate(row))
                .list();
    }

    private static Candidate candidate(final ResultSet row) throws SQLException {
        return new Candidate(row.getObject("id", UUID.class),
                ClothingCategory.valueOf(row.getString("category")),
                values(row, "seasons", Season::valueOf).stream().collect(Collectors.toSet()),
                values(row, "weather", Weather::valueOf).stream().collect(Collectors.toSet()),
                text(row, "type"), values(row, "colors", Function.identity()),
                text(row, "formality"), text(row, "description"));
    }

    private static String text(final ResultSet row, final String column) throws SQLException {
        return Objects.requireNonNullElse(row.getString(column), "");
    }

    /** An untagged item has no array at all. */
    private static <T> List<T> values(final ResultSet row, final String column, final Function<String, T> parse)
            throws SQLException {
        final var array = row.getArray(column);
        return array == null ? List.of() : Arrays.stream((String[]) array.getArray()).map(parse).toList();
    }
}
