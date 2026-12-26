package app.wardrobequest.doll;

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
    private final PhotoDollArtist artist;
    private final PhotoDollCanvas canvas;
    private final PhotoDollProperties properties;

    PhotoDollService(final UserRepository users, final FileStorage files, final PhotoDollArtist artist,
            final PhotoDollCanvas canvas, final PhotoDollProperties properties) {
        this.users = users;
        this.files = files;
        this.artist = artist;
        this.canvas = canvas;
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
        final var doll = canvas.doll(artist.draw(canvas.reference(), photo, type));
        final var key = UUID.randomUUID().toString();
        files.put(key, doll);
        delete(email);
        users.savePhotoDoll(email, key);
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
