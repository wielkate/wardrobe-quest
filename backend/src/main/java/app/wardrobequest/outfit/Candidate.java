package app.wardrobequest.outfit;

import app.wardrobequest.generation.ClothingCategory;
import app.wardrobequest.tagging.Season;
import app.wardrobequest.tagging.Weather;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * An item that may go into an outfit. Empty text, colors, seasons or weather mean they are not known.
 * The first color is the main one.
 */
record Candidate(UUID id, ClothingCategory category, Set<Season> seasons, Set<Weather> weather, String type,
        List<String> colors, String formality, String description) {

    Candidate {
        seasons = Set.copyOf(seasons);
        weather = Set.copyOf(weather);
        colors = List.copyOf(colors);
    }
}
