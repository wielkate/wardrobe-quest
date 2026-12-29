package app.wardrobequest.outfit;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Tagged items without photos, for the evaluations. */
final class SampleWardrobe {

    private static final List<Item> ITEMS = List.of(
            new Item("white shirt", "TOP", "SPRING,AUTUMN,WINTER", "WARM,MILD,COLD"),
            new Item("tank top", "TOP", "SUMMER", "HOT,WARM"),
            new Item("wool sweater", "TOP", "AUTUMN,WINTER", "COLD"),
            new Item("jeans", "BOTTOM", "SPRING,AUTUMN,WINTER", "WARM,MILD,COLD"),
            new Item("shorts", "BOTTOM", "SUMMER", "HOT"),
            new Item("linen dress", "DRESS", "SUMMER", "HOT,WARM"),
            new Item("white sneakers", "SHOES", "SPRING,SUMMER,AUTUMN", "HOT,WARM,MILD"),
            new Item("sandals", "SHOES", "SUMMER", "HOT,WARM"),
            new Item("waterproof ankle boots", "SHOES", "SPRING,AUTUMN,WINTER", "MILD,COLD,RAIN"),
            new Item("snow boots", "SHOES", "WINTER", "COLD,SNOW"),
            new Item("rain jacket", "OUTERWEAR", "SPRING,AUTUMN", "MILD,RAIN"),
            new Item("winter parka", "OUTERWEAR", "WINTER", "COLD,SNOW"),
            // No temperature tags, so the filter keeps it on a hot day and the model has to leave it out.
            new Item("thick denim jacket", "OUTERWEAR", "SPRING,SUMMER", ""));

    private SampleWardrobe() {
    }

    static void addTo(final JdbcClient jdbc, final UUID ownerId) {
        ITEMS.forEach(item -> jdbc.sql("""
                        INSERT INTO clothing_item
                            (id, owner_id, file_key, content_type, category, type, seasons, weather, description)
                        VALUES (?, ?, ?, 'image/png', ?, ?, string_to_array(?, ','), string_to_array(?, ','), ?)
                        """)
                .params(id(item.name()), ownerId, id(item.name()).toString(), item.category(), item.name(),
                        item.seasons(), item.weather(), "A " + item.name() + ".")
                .update());
    }

    static UUID id(final String name) {
        return UUID.nameUUIDFromBytes(name.getBytes());
    }

    static String name(final UUID id) {
        return ITEMS.stream().map(Item::name).filter(name -> id(name).equals(id)).findFirst().orElseThrow();
    }

    private record Item(String name, String category, String seasons, String weather) {
    }
}
