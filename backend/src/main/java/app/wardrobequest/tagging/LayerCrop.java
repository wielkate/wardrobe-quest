package app.wardrobequest.tagging;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;

/** Cuts the empty canvas around an item, so the model sees the item large and costs fewer tokens. */
final class LayerCrop {

    static {
        // ImageIO would otherwise buffer images in temporary files.
        ImageIO.setUseCache(false);
    }

    private LayerCrop() {
    }

    static byte[] crop(final byte[] layer) {
        try {
            final var image = ImageIO.read(new ByteArrayInputStream(layer));
            final var bytes = new ByteArrayOutputStream();
            ImageIO.write(visiblePart(image), "png", bytes);
            return bytes.toByteArray();
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static BufferedImage visiblePart(final BufferedImage image) {
        var left = image.getWidth();
        var top = image.getHeight();
        var right = -1;
        var bottom = -1;
        for (var y = 0; y < image.getHeight(); y++) {
            for (var x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return right < 0 ? image : image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }
}
