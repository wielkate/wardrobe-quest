package app.wardrobequest.generation;

import app.wardrobequest.user.DollModel;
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

/**
 * The image model needs sides that are multiples of 16, so the doll is padded on the right and bottom
 * before generation and the result is cropped back. Nothing is scaled, so layers stay aligned.
 */
@Component
final class DollCanvas {

    private static final int SIDE_MULTIPLE = 16;

    static {
        // ImageIO would otherwise buffer images in temporary files.
        ImageIO.setUseCache(false);
    }

    private final Path folder;

    DollCanvas(final ComfyProperties properties) {
        this.folder = Path.of(properties.dollDir());
    }

    Reference reference(final DollModel model) {
        final var doll = read(folder.resolve(model.file()));
        final var width = roundUp(doll.getWidth());
        final var height = roundUp(doll.getHeight());
        final var padded = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        final var graphics = padded.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, width, height);
        graphics.drawImage(doll, 0, 0, null);
        graphics.dispose();
        return new Reference(png(padded), width, height);
    }

    /** Returns a transparent PNG of the doll's size, without the metadata ComfyUI embeds. */
    byte[] toLayer(final DollModel model, final byte[] generated) {
        final var doll = read(folder.resolve(model.file()));
        final var source = decode(generated);
        if (source.getWidth() < doll.getWidth() || source.getHeight() < doll.getHeight()
                || !source.getColorModel().hasAlpha()) {
            throw new GenerationException(GenerationException.Reason.FAILED);
        }
        final var layer = new BufferedImage(doll.getWidth(), doll.getHeight(), BufferedImage.TYPE_INT_ARGB);
        final var graphics = layer.createGraphics();
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        if (isEmpty(layer)) {
            throw new GenerationException(GenerationException.Reason.FAILED);
        }
        return png(layer);
    }

    private static boolean isEmpty(final BufferedImage image) {
        final var pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
        for (final var pixel : pixels) {
            if ((pixel >>> 24) > 127) {
                return false;
            }
        }
        return true;
    }

    private static int roundUp(final int side) {
        return Math.ceilDiv(side, SIDE_MULTIPLE) * SIDE_MULTIPLE;
    }

    private static BufferedImage read(final Path path) {
        try {
            return decode(Files.readAllBytes(path));
        } catch (final IOException exception) {
            throw new UncheckedIOException("Cannot read the doll image", exception);
        }
    }

    private static BufferedImage decode(final byte[] content) {
        try {
            final var image = ImageIO.read(new ByteArrayInputStream(content));
            if (image == null) {
                throw new GenerationException(GenerationException.Reason.FAILED);
            }
            return image;
        } catch (final IOException exception) {
            throw new GenerationException(GenerationException.Reason.FAILED);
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

    record Reference(byte[] png, int width, int height) {
    }
}
