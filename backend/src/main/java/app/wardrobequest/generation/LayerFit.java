package app.wardrobequest.generation;

import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Shrinks and moves a drawn item into its area, because the image model does not keep to the doll's size. */
final class LayerFit {

    private LayerFit() {
    }

    /** Never enlarges, and returns a layer that is already inside the area unchanged. */
    static BufferedImage into(final BufferedImage layer, final LayerArea area) {
        final var drawn = drawnBounds(layer);
        final var scale = Math.min(1.0,
                Math.min((double) area.width() / drawn.width, (double) area.height() / drawn.height));
        final var width = (int) Math.round(drawn.width * scale);
        final var height = (int) Math.round(drawn.height * scale);
        final var x = Math.clamp((int) Math.round(drawn.getCenterX() - width / 2.0), area.left(), area.right() - width);
        final var y = Math.clamp(drawn.y, area.top(), area.bottom() - height);
        if (scale == 1.0 && x == drawn.x && y == drawn.y) {
            return layer;
        }
        final var fitted = new BufferedImage(layer.getWidth(), layer.getHeight(), BufferedImage.TYPE_INT_ARGB);
        final var graphics = fitted.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(layer, x, y, x + width, y + height,
                drawn.x, drawn.y, drawn.x + drawn.width, drawn.y + drawn.height, null);
        graphics.dispose();
        return fitted;
    }

    /** The smallest rectangle around the pixels that are more opaque than not; empty when there are none. */
    static Rectangle drawnBounds(final BufferedImage image) {
        var left = image.getWidth();
        var top = image.getHeight();
        var right = -1;
        var bottom = -1;
        for (var y = 0; y < image.getHeight(); y++) {
            for (var x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 127) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return right < 0 ? new Rectangle() : new Rectangle(left, top, right - left + 1, bottom - top + 1);
    }
}
