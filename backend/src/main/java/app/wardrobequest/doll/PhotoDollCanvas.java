package app.wardrobequest.doll;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

/** Prepares the reference image for the model and turns its answer into a doll. */
@Component
final class PhotoDollCanvas {

    static {
        // ImageIO would otherwise buffer images in temporary files.
        ImageIO.setUseCache(false);
    }

    private final Path original;

    PhotoDollCanvas(final PhotoDollProperties properties) {
        this.original = Path.of(properties.dollDir()).resolve("base.png");
    }

    /** The original doll, centred on a white 9:16 sheet. */
    byte[] reference() {
        final var doll = original();
        final var width = doll.getHeight() * 9 / 16;
        final var sheet = new BufferedImage(width, doll.getHeight(), BufferedImage.TYPE_INT_RGB);
        final var graphics = sheet.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, width, doll.getHeight());
        graphics.drawImage(doll, (width - doll.getWidth()) / 2, 0, null);
        graphics.dispose();
        return png(sheet);
    }

    byte[] doll(final byte[] drawing) {
        try {
            final var image = ImageIO.read(new ByteArrayInputStream(drawing));
            if (image == null) {
                throw new PhotoDollException(PhotoDollException.Reason.FAILED);
            }
            return png(DollCutout.cut(image, original()));
        } catch (final IOException exception) {
            throw new PhotoDollException(PhotoDollException.Reason.FAILED);
        }
    }

    private BufferedImage original() {
        try {
            return ImageIO.read(new ByteArrayInputStream(Files.readAllBytes(original)));
        } catch (final IOException exception) {
            throw new UncheckedIOException("Cannot read the doll image", exception);
        }
    }

    private static byte[] png(final BufferedImage image) {
        try {
            final var bytes = new ByteArrayOutputStream();
            ImageIO.write(image, "png", bytes);
            return bytes.toByteArray();
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
