package app.wardrobequest.outfit;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** An outfit the user approved earlier. */
record SavedOutfit(UUID id, Instant createdAt, List<Outfit.Piece> items) {
}
