package app.wardrobequest.tagging;

import app.wardrobequest.openrouter.OpenRouterProperties;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Shows and changes the tags of a user's own item. */
@Service
final class TagEditor {

    private static final Logger LOG = LoggerFactory.getLogger(TagEditor.class);

    private final TagRepository tags;
    private final Embedder embedder;
    private final OpenRouterProperties openRouter;
    private final TaggingProperties properties;

    TagEditor(final TagRepository tags, final Embedder embedder, final OpenRouterProperties openRouter,
            final TaggingProperties properties) {
        this.tags = tags;
        this.embedder = embedder;
        this.openRouter = openRouter;
        this.properties = properties;
    }

    /** Empty when the item has not been tagged. */
    Optional<ItemTags> find(final UUID ownerId, final UUID itemId) {
        requireOwned(ownerId, itemId);
        return tags.find(ownerId, itemId);
    }

    /** The user's tags are kept even when the new description cannot be embedded. */
    void update(final UUID ownerId, final UUID itemId, final ItemTags changed) {
        requireOwned(ownerId, itemId);
        if (tags.update(ownerId, itemId, changed) && openRouter.isConfigured()) {
            embed(itemId, changed.description());
        }
    }

    private void embed(final UUID itemId, final String description) {
        try {
            tags.saveEmbedding(itemId, description, embedder.embed(description), properties.embeddingModel());
        } catch (final RuntimeException exception) {
            LOG.error("Item {} was saved without an embedding", itemId, exception);
        }
    }

    private void requireOwned(final UUID ownerId, final UUID itemId) {
        if (!tags.ownsItem(ownerId, itemId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
