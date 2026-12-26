package app.wardrobequest.tagging;

import app.wardrobequest.generation.ClothingCategory;
import app.wardrobequest.openrouter.OpenRouterProperties;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/** Tags a saved item. Only the generated layer is sent out, never the photo. */
@Service
@EnableConfigurationProperties(TaggingProperties.class)
public class ItemTagger {

    private static final Logger LOG = LoggerFactory.getLogger(ItemTagger.class);

    private final VisionTagger vision;
    private final Embedder embedder;
    private final TagRepository tags;
    private final OpenRouterProperties openRouter;
    private final TaggingProperties properties;

    ItemTagger(final VisionTagger vision, final Embedder embedder, final TagRepository tags,
            final OpenRouterProperties openRouter, final TaggingProperties properties) {
        this.vision = vision;
        this.embedder = embedder;
        this.tags = tags;
        this.openRouter = openRouter;
        this.properties = properties;
    }

    /** A failure leaves the item untagged: losing a drawn item would be worse than missing tags. */
    public void tag(final UUID itemId, final ClothingCategory category, final byte[] layer) {
        if (!openRouter.isConfigured()) {
            return;
        }
        try {
            final var found = vision.tag(category, LayerCrop.crop(layer));
            final var embedding = embedder.embed(found.description());
            tags.save(itemId, found, embedding, properties.embeddingModel());
        } catch (final RuntimeException exception) {
            LOG.error("Item {} was saved without tags", itemId, exception);
        }
    }
}
