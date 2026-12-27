package app.wardrobequest.outfit;

import app.wardrobequest.generation.ClothingCategory;
import app.wardrobequest.weather.DayConditions;
import java.util.List;

/**
 * Today's outfits, or the categories that have nothing suitable to wear today. The options are every item
 * that suits today, for the user to swap in.
 */
record Suggestions(DayConditions weather, List<Outfit> outfits, List<ClothingCategory> missing,
        List<Outfit.Piece> options) {
}
