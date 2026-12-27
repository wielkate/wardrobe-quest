package app.wardrobequest.outfit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static app.wardrobequest.generation.ClothingCategory.ACCESSORY;
import static app.wardrobequest.generation.ClothingCategory.BOTTOM;
import static app.wardrobequest.generation.ClothingCategory.DRESS;
import static app.wardrobequest.generation.ClothingCategory.OUTERWEAR;
import static app.wardrobequest.generation.ClothingCategory.SHOES;
import static app.wardrobequest.generation.ClothingCategory.TOP;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class OutfitRulesTests {

    @Test
    void namesWhatIsMissing() {
        assertEquals(List.of(BOTTOM, SHOES),
                OutfitRules.missing(List.of(TOP)));
        assertEquals(List.of(), OutfitRules.missing(List.of(DRESS, SHOES)));
    }

    @Test
    void acceptsATopWithABottomAndShoes() {
        assertTrue(OutfitRules.isComplete(List.of(TOP, BOTTOM, SHOES)));
    }

    @Test
    void acceptsADressWithOptionalLayerAndAccessories() {
        assertTrue(OutfitRules.isComplete(List.of(DRESS, SHOES, OUTERWEAR, ACCESSORY, ACCESSORY)));
    }

    @Test
    void rejectsAnOutfitWithoutShoes() {
        assertFalse(OutfitRules.isComplete(List.of(TOP, BOTTOM)));
    }

    @Test
    void rejectsATopWithoutABottom() {
        assertFalse(OutfitRules.isComplete(List.of(TOP, SHOES)));
    }

    @Test
    void rejectsADressWornWithATop() {
        assertFalse(OutfitRules.isComplete(List.of(DRESS, TOP, SHOES)));
    }

    @Test
    void rejectsTwoLayersOfOuterwear() {
        assertFalse(OutfitRules.isComplete(List.of(DRESS, SHOES, OUTERWEAR, OUTERWEAR)));
    }
}
