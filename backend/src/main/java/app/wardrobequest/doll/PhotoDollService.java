package app.wardrobequest.doll;

import app.wardrobequest.openrouter.OpenRouterProperties;
import app.wardrobequest.generation.BackgroundRemover;
import app.wardrobequest.generation.GenerationException;
import app.wardrobequest.storage.FileStorage;
import app.wardrobequest.storage.ImageType;
import app.wardrobequest.user.UserRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Draws, serves and deletes a user's own doll. Only the drawing is stored, never the photo. */
@Service
final class PhotoDollService {

    static final int DRAWING_LIMIT = 5;

    private final UserRepository users;
    private final FileStorage files;
    private final OpenRouterClient openRouter;
    private final BackgroundRemover backgroundRemover;
    private final DollImages images;
    private final OpenRouterProperties properties;

    PhotoDollService(final UserRepository users, final FileStorage files, final OpenRouterClient openRouter,
            final BackgroundRemover backgroundRemover, final DollImages images,
            final OpenRouterProperties properties) {
        this.users = users;
        this.files = files;
        this.openRouter = openRouter;
        this.backgroundRemover = backgroundRemover;
        this.images = images;
        this.properties = properties;
    }

    boolean isAvailable() {
        return properties.isConfigured();
    }

    void draw(final String email, final byte[] photo) {
        final var type = ImageType.detect(photo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE));
        if (!isAvailable()) {
            throw new PhotoDollException(PhotoDollException.Reason.UNAVAILABLE);
        }
        if (!users.startPhotoDrawing(email, DRAWING_LIMIT)) {
            throw new PhotoDollException(PhotoDollException.Reason.LIMIT);
        }
        final var doll = images.fit(removeBackground(openRouter.draw(images.reference(), photo, type)));
        final var key = UUID.randomUUID().toString();
        files.put(key, doll);
        delete(email);
        users.savePhotoDoll(email, key);
    }

    private byte[] removeBackground(final byte[] drawing) {
        final var type = ImageType.detect(drawing)
                .orElseThrow(() -> new PhotoDollException(PhotoDollException.Reason.FAILED));
        try {
            return backgroundRemover.remove(drawing, type.extension());
        } catch (final GenerationException exception) {
            throw new PhotoDollException(PhotoDollException.Reason.UNAVAILABLE);
        }
    }

    byte[] read(final String email) {
        final var key = users.findByEmail(email).orElseThrow().photoDollKey();
        if (key == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return files.get(key);
    }

    void delete(final String email) {
        final var key = users.findByEmail(email).orElseThrow().photoDollKey();
        if (key != null) {
            files.delete(key);
            users.savePhotoDoll(email, null);
        }
    }
}
