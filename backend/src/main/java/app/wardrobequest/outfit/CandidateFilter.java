package app.wardrobequest.outfit;

import app.wardrobequest.tagging.Season;
import app.wardrobequest.tagging.Weather;
import java.util.List;

/**
 * Drops the items that do not suit the day. The temperature tags decide; the season counts only for an item
 * without them. An item with unknown tags is kept, so untagged items can still be suggested. Rain and snow
 * are not filtered on: not every item of an outfit has to suit them.
 */
final class CandidateFilter {

    private CandidateFilter() {
    }

    /** @param temperature HOT, WARM, MILD or COLD */
    static List<Candidate> suitable(final List<Candidate> items, final Season season, final Weather temperature) {
        if (temperature == Weather.RAIN || temperature == Weather.SNOW) {
            throw new IllegalArgumentException(temperature + " is not a temperature");
        }
        return items.stream()
                .filter(item -> suits(item, season, temperature))
                .toList();
    }

    private static boolean suits(final Candidate item, final Season season, final Weather temperature) {
        // An item tagged only for rain or snow says nothing about temperature.
        final var untagged = item.weather().stream()
                .allMatch(weather -> weather == Weather.RAIN || weather == Weather.SNOW);
        if (untagged) {
            return item.seasons().isEmpty() || item.seasons().contains(season);
        }
        return item.weather().contains(temperature);
    }
}
