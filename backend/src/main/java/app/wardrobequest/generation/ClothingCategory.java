package app.wardrobequest.generation;

import java.util.Optional;

/** What kind of item a photo shows, and how to describe it to the image model. */
public enum ClothingCategory {
    TOP("top", "placed on the doll's upper body, with the neckline at the base of the neck, below the chin, "
            + "and the hem at the hips", new LayerArea(105, 350, 525, 860)),
    BOTTOM("pair of trousers, shorts or skirt", "placed from the doll's waist down"),
    DRESS("dress", "placed from the doll's shoulders or chest down"),
    OUTERWEAR("jacket or coat", "worn open or closed exactly as photographed, placed on the doll's upper body and arms"),
    SHOES("pair of shoes", "one shoe on each of the doll's feet"),
    ACCESSORY("accessory", "placed where the doll would wear or carry it");

    private final String item;
    private final String placement;

    private final LayerArea area;

    ClothingCategory(final String item, final String placement) {
        this(item, placement, null);
    }

    ClothingCategory(final String item, final String placement, final LayerArea area) {
        this.item = item;
        this.placement = placement;
        this.area = area;
    }

    /** Where the layer must stay on web/public/doll/base.png; empty when it is used as drawn. */
    Optional<LayerArea> area() {
        return Optional.ofNullable(area);
    }

    String prompt() {
        return """
                Draw the %s from image 2 as a 2D dress-up game clothing layer for the doll in image 1, \
                %s. Match the doll's pose, proportions, scale and illustrated art style, with the same outlines and shading. \
                Keep the original colors, pattern, material and details of the item. \
                Draw only the item: no doll, no body, no skin, no hair, no other clothes, no shadow, no text. \
                Plain flat light grey background."""
                .formatted(item, placement);
    }
}
