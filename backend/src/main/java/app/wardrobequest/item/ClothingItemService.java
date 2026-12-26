package app.wardrobequest.item;

import app.wardrobequest.generation.ClothingCategory;
import app.wardrobequest.generation.ClothingGenerator;
import app.wardrobequest.storage.FileStorage;
import app.wardrobequest.storage.ImageType;
import app.wardrobequest.user.DollModel;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
final class ClothingItemService {

    private final ClothingItemRepository items;
    private final FileStorage files;
    private final ClothingGenerator generator;

    ClothingItemService(final ClothingItemRepository items, final FileStorage files,
            final ClothingGenerator generator) {
        this.items = items;
        this.files = files;
        this.generator = generator;
    }

    /** Stores only the generated layer. The photo itself is never saved. */
    UUID add(final UUID ownerId, final DollModel doll, final ClothingCategory category, final byte[] photo) {
        final var type = ImageType.detect(photo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE));
        final var layer = generator.generate(doll, category, photo, type.extension());
        final var fileKey = UUID.randomUUID().toString();
        files.put(fileKey, layer);
        return items.insert(ownerId, fileKey, ImageType.PNG.contentType(), category);
    }

    List<ClothingItem> list(final UUID ownerId) {
        return items.findAll(ownerId);
    }

    ClothingItem get(final UUID ownerId, final UUID id) {
        return items.find(ownerId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    byte[] read(final ClothingItem item) {
        return files.get(item.fileKey());
    }

    void delete(final UUID ownerId, final UUID id) {
        final var item = get(ownerId, id);
        items.delete(ownerId, id);
        files.delete(item.fileKey());
    }
}
