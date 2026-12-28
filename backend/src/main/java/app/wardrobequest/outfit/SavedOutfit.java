package app.wardrobequest.outfit;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * An outfit the user approved earlier.
 *
 * @param items the items that are still in the wardrobe
 * @param available false once any of the items has been deleted
 */
record SavedOutfit(UUID id, Instant createdAt, List<Outfit.Piece> items, boolean available) {
}
