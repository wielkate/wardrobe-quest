package app.wardrobequest.item;

import app.wardrobequest.storage.FileStorage;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
final class ClothingItemService {

    private final ClothingItemRepository items;
    private final FileStorage files;

    ClothingItemService(final ClothingItemRepository items, final FileStorage files) {
        this.items = items;
        this.files = files;
    }

    UUID add(final UUID ownerId, final byte[] content) {
        final var type = ImageType.detect(content)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE));
        final var fileKey = UUID.randomUUID().toString();
        files.put(fileKey, content);
        return items.insert(ownerId, fileKey, type.contentType());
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
