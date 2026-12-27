package app.wardrobequest.outfit;

import app.wardrobequest.generation.ClothingCategory;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * An outfit is a top and a bottom, or a dress, plus shoes. Outerwear is an optional layer,
 * and any number of accessories may be added.
 */
final class OutfitRules {

    private OutfitRules() {
    }

    /** @param categories the category of each item in the outfit */
    static boolean isComplete(final Collection<ClothingCategory> categories) {
        final var tops = count(categories, ClothingCategory.TOP);
        final var bottoms = count(categories, ClothingCategory.BOTTOM);
        final var dresses = count(categories, ClothingCategory.DRESS);
        final var separates = tops == 1 && bottoms == 1 && dresses == 0;
        final var dress = dresses == 1 && tops == 0 && bottoms == 0;
        return (separates || dress)
                && count(categories, ClothingCategory.SHOES) == 1
                && count(categories, ClothingCategory.OUTERWEAR) <= 1;
    }

    /** The categories that must be added before any outfit is possible. A dress makes up for a top and a bottom. */
    static List<ClothingCategory> missing(final Collection<ClothingCategory> available) {
        final var required = available.contains(ClothingCategory.DRESS)
                ? Stream.of(ClothingCategory.SHOES)
                : Stream.of(ClothingCategory.TOP, ClothingCategory.BOTTOM, ClothingCategory.SHOES);
        return required.filter(category -> !available.contains(category)).toList();
    }

    private static int count(final Collection<ClothingCategory> categories, final ClothingCategory category) {
        return Collections.frequency(categories, category);
    }
}
