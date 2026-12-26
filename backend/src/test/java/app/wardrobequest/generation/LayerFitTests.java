package app.wardrobequest.generation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

final class LayerFitTests {

    private static final LayerArea TOP = ClothingCategory.TOP.area().orElseThrow();

    @Test
    void shrinksAnOversizedTopIntoItsArea() {
        final var fitted = LayerFit.into(layer(new Rectangle(0, 300, 629, 750)), TOP);

        final var drawn = LayerFit.drawnBounds(fitted);
        assertEquals(TOP.top(), drawn.y);
        assertEquals(TOP.width(), drawn.width, 2);
        assertEquals(TOP.left(), drawn.x, 2);
    }

    @Test
    void movesATopThatStartsAboveTheNeck() {
        final var fitted = LayerFit.into(layer(new Rectangle(200, 250, 200, 300)), TOP);

        assertEquals(new Rectangle(200, TOP.top(), 200, 300), LayerFit.drawnBounds(fitted));
    }

    @Test
    void leavesATopThatAlreadyFits() {
        final var layer = layer(new Rectangle(200, 480, 230, 130));

        assertSame(layer, LayerFit.into(layer, TOP));
    }

    private static BufferedImage layer(final Rectangle drawn) {
        final var image = new BufferedImage(629, 1800, BufferedImage.TYPE_INT_ARGB);
        final var graphics = image.createGraphics();
        graphics.setColor(Color.RED);
        graphics.fill(drawn);
        graphics.dispose();
        return image;
    }
}
