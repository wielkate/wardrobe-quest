package app.wardrobequest.tagging;

import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Objects;

/** What is known about one item, from the vision model or the user. The first color is the main one. */
record ItemTags(@Size(max = 60) String type, @Size(max = 15) List<Color> colors, @Size(max = 60) String material,
        @Size(max = 60) String pattern, @Size(max = 4) List<Season> seasons, @Size(max = 6) List<Weather> weather,
        @Size(max = 60) String style, Formality formality, @Size(max = 500) String description) {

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
