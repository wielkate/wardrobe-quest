package app.wardrobequest.doll;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * The reference sent to OpenRouter, and the fitting of the result: its hands and feet are moved onto those
 * of the original doll, so clothing layers line up.
 */
@Component
final class DollImages {

    /** Rows below this hold the hands and feet, which hair does not widen. */
    private static final double HANDS_TOP = 0.44;
    private static final double MAX_RESCALE = 1.25;

    static {
        // ImageIO would otherwise buffer images in temporary files.
        ImageIO.setUseCache(false);
    }

    private final Path original;

    DollImages(@Value("${app.comfy.doll-dir}") final String dollDir) {
        this.original = Path.of(dollDir).resolve("base.png");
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

    byte[] fit(final byte[] cutout) {
        try {
            final var image = ImageIO.read(new ByteArrayInputStream(cutout));
            if (image == null) {
                throw new PhotoDollException(PhotoDollException.Reason.FAILED);
            }
            final var doll = original();
            return png(align(scaleToHeight(image, doll.getHeight()), doll));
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

    private static BufferedImage scaleToHeight(final BufferedImage image, final int height) {
        final var width = Math.round((float) image.getWidth() * height / image.getHeight());
        final var scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final var graphics = scaled.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(image, 0, 0, width, height, null);
        graphics.dispose();
        return scaled;
    }

    private static BufferedImage align(final BufferedImage doll, final BufferedImage original) {
        final var from = handsAndFeet(doll);
        final var to = handsAndFeet(original);
        final var scale = (double) to.width() / from.width();
        if (scale > MAX_RESCALE || scale < 1 / MAX_RESCALE) {
            throw new PhotoDollException(PhotoDollException.Reason.FAILED);
        }
        final var result = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_ARGB);
        final var graphics = result.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.translate(to.center(), to.bottom());
        graphics.scale(scale, scale);
        graphics.translate(-from.center(), -from.bottom());
        graphics.drawImage(doll, 0, 0, null);
        graphics.dispose();
        return result;
    }

    private static Extent handsAndFeet(final BufferedImage image) {
        var left = image.getWidth();
        var right = -1;
        var bottom = -1;
        for (var y = (int) (image.getHeight() * HANDS_TOP); y < image.getHeight(); y++) {
            for (var x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 127) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    bottom = y;
                }
            }
        }
        if (right < 0) {
            throw new PhotoDollException(PhotoDollException.Reason.FAILED);
        }
        return new Extent(left, right + 1, bottom + 1);
    }

    private record Extent(int left, int right, int bottom) {

        int width() {
            return right - left;
        }

        double center() {
            return (left + right) / 2.0;
        }
    }
}
