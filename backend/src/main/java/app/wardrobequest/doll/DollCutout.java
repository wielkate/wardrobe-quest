package app.wardrobequest.doll;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;

/**
 * Turns a drawing on white into a transparent doll on the shared canvas. Its hands and feet are moved onto
 * those of the original doll, so clothing layers line up.
 */
final class DollCutout {

    private static final int WHITE = 238;
    /** Smaller enclosed white areas are eyes, teeth or highlights. */
    private static final int HOLE_PIXELS = 30;
    private static final double FACE_BOTTOM = 1.0 / 3;
    /** Rows below this hold the hands and feet, which hair does not widen. */
    private static final double HANDS_TOP = 0.44;
    private static final double MAX_RESCALE = 1.25;

    private DollCutout() {
    }

    static BufferedImage cut(final BufferedImage drawing, final BufferedImage original) {
        final var scaled = scaleToHeight(drawing, original.getHeight());
        removeBackground(scaled);
        return align(scaled, original);
    }

    private static BufferedImage scaleToHeight(final BufferedImage image, final int height) {
        final var width = Math.round((float) image.getWidth() * height / image.getHeight());
        final var scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        final var graphics = scaled.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, width, height);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(image, 0, 0, width, height, null);
        graphics.dispose();
        return scaled;
    }

    /** Clears white areas that reach the edge, and larger enclosed ones below the face. */
    private static void removeBackground(final BufferedImage image) {
        final var width = image.getWidth();
        final var height = image.getHeight();
        final var pixels = image.getRGB(0, 0, width, height, null, 0, width);
        final var seen = new boolean[pixels.length];
        final var area = new int[pixels.length];
        final var queue = new ArrayDeque<Integer>();
        for (var start = 0; start < pixels.length; start++) {
            if (seen[start] || !isWhite(pixels[start])) {
                continue;
            }
            var size = 0;
            var touchesEdge = false;
            var rows = 0L;
            seen[start] = true;
            queue.add(start);
            while (!queue.isEmpty()) {
                final int index = queue.remove();
                final var x = index % width;
                final var y = index / width;
                area[size++] = index;
                rows += y;
                touchesEdge |= x == 0 || y == 0 || x == width - 1 || y == height - 1;
                for (final var next : new int[] {x > 0 ? index - 1 : -1, x < width - 1 ? index + 1 : -1,
                        index - width, index + width}) {
                    if (next >= 0 && next < pixels.length && !seen[next] && isWhite(pixels[next])) {
                        seen[next] = true;
                        queue.add(next);
                    }
                }
            }
            if (touchesEdge || size > HOLE_PIXELS && rows / size > height * FACE_BOTTOM) {
                for (var i = 0; i < size; i++) {
                    image.setRGB(area[i] % width, area[i] / width, 0);
                }
            }
        }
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

    private static boolean isWhite(final int argb) {
        return (argb >> 16 & 0xFF) >= WHITE && (argb >> 8 & 0xFF) >= WHITE && (argb & 0xFF) >= WHITE;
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
