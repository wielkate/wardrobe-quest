package app.wardrobequest.item;

import app.wardrobequest.generation.ClothingCategory;
import java.util.UUID;

record ClothingItem(UUID id, String fileKey, String contentType, ClothingCategory category) {
}
