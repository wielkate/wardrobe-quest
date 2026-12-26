package app.wardrobequest.generation;

/** What kind of item a photo shows, and how to describe it to the image model. */
public enum ClothingCategory {
    TOP("top", "covering her upper body down to the hips", "top, shirt, sweater"),
    BOTTOM("pair of trousers, shorts or skirt", "sitting on her waist and following her hips and legs",
            "trousers, shorts, skirt"),
    DRESS("dress", "following her shoulders or chest, waist and hips", "dress"),
    OUTERWEAR("jacket or coat", "worn open or closed exactly as photographed", "jacket, coat"),
    SHOES("pair of shoes", "one on each foot, following the shape of her feet", "shoe:2"),
    ACCESSORY("accessory", "worn or carried where it belongs", "hat, bag, scarf, gloves:2, belt, jewelry:3");

    private final String item;
    private final String fit;
    private final String segmentPrompt;

    ClothingCategory(final String item, final String fit, final String segmentPrompt) {
        this.item = item;
        this.fit = fit;
        this.segmentPrompt = segmentPrompt;
    }

    /** The words that find the item on the dressed doll; ":2" allows two of them. */
    String segmentPrompt() {
        return segmentPrompt;
    }

    String prompt() {
        return """
                Dress the doll from image 1 in the %s from image 2, %s. \
                Reshape the item to fit the doll's body as a 2D dress-up game drawing: it follows her proportions and pose, \
                and any sleeves run down along her arms, keeping their real length. \
                Keep the original colors, pattern, material and details of the item. \
                Draw it in the doll's illustrated art style, with the same outlines and shading. \
                Keep the doll's pose, size and position exactly as in image 1, with her hair behind the item. \
                Add no other clothes and no text. Plain white background."""
                .formatted(item, fit);
    }
}
