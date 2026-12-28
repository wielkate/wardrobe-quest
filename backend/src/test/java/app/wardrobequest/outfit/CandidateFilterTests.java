package app.wardrobequest.outfit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import app.wardrobequest.generation.ClothingCategory;
import app.wardrobequest.tagging.Season;
import app.wardrobequest.tagging.Weather;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class CandidateFilterTests {

    @Test
    void letsTheTemperatureDecide() {
        final var coat = item(Set.of(Season.WINTER), Set.of(Weather.COLD));
        final var sundress = item(Set.of(Season.SUMMER), Set.of(Weather.HOT));
        final var autumnCoat = item(Set.of(Season.AUTUMN), Set.of(Weather.COLD));

        assertEquals(List.of(coat, autumnCoat), filter(List.of(coat, sundress, autumnCoat)));
    }

    @Test
    void usesTheSeasonWithoutTemperatureTags() {
        final var winter = item(Set.of(Season.WINTER), Set.of());
        final var summer = item(Set.of(Season.SUMMER), Set.of(Weather.RAIN));

        assertEquals(List.of(winter), filter(List.of(winter, summer)));
    }

    @Test
    void keepsItemsWithUnknownTags() {
        final var untagged = item(Set.of(), Set.of());
        final var rainOnly = item(Set.of(), Set.of(Weather.RAIN));

        assertEquals(List.of(untagged, rainOnly), filter(List.of(untagged, rainOnly)));
    }

    @Test
    void rejectsRainAsATemperature() {
        assertThrows(IllegalArgumentException.class,
                () -> CandidateFilter.suitable(List.of(), Season.AUTUMN, Weather.RAIN));
    }

    private static List<Candidate> filter(final List<Candidate> items) {
        return CandidateFilter.suitable(items, Season.WINTER, Weather.COLD);
    }

    private static Candidate item(final Set<Season> seasons, final Set<Weather> weather) {
        return new Candidate(UUID.randomUUID(), ClothingCategory.TOP, seasons, weather, "", List.of(), "", "");
    }
}
