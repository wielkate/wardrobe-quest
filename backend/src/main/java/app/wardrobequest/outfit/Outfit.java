package app.wardrobequest.outfit;

import app.wardrobequest.generation.ClothingCategory;
import java.util.List;
import java.util.UUID;

/** A checked outfit and why the stylist chose it. */
record Outfit(List<Piece> items, String reason) {

    record Piece(UUID id, ClothingCategory category) {
    }
}
