package app.wardrobequest.tagging;

import java.util.List;
import java.util.Objects;

/** What the vision model says about one item. The first color is the main one. */
record ItemTags(String type, List<Color> colors, String material, String pattern, List<Season> seasons,
        List<Weather> weather, String style, Formality formality, String description) {

    ItemTags {
        Objects.requireNonNull(type);
        colors = List.copyOf(colors);
        Objects.requireNonNull(material);
        Objects.requireNonNull(pattern);
        seasons = List.copyOf(seasons);
        weather = List.copyOf(weather);
        Objects.requireNonNull(style);
        Objects.requireNonNull(formality);
        Objects.requireNonNull(description);
    }

    enum Color {
        BLACK, WHITE, GREY, BEIGE, BROWN, RED, ORANGE, YELLOW, GREEN, BLUE, NAVY, PURPLE, PINK, GOLD, SILVER
    }

    enum Season {
        SPRING, SUMMER, AUTUMN, WINTER
    }

    enum Weather {
        HOT, WARM, MILD, COLD, RAIN, SNOW
    }

    enum Formality {
        LOUNGE, CASUAL, SMART_CASUAL, BUSINESS, FORMAL
    }
}
