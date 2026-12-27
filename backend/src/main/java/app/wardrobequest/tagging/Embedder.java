package app.wardrobequest.tagging;

import app.wardrobequest.openrouter.OpenRouterApi;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Turns a description into a vector. */
@Component
final class Embedder {

    /** The size of the embedding column. */
    static final int DIMENSIONS = 1536;

    private final OpenRouterApi api;
    private final JsonMapper json;
    private final TaggingProperties properties;

    Embedder(final OpenRouterApi api, final JsonMapper json, final TaggingProperties properties) {
        this.api = api;
        this.json = json;
        this.properties = properties;
    }

    /** @return the vector as pgvector reads it, such as "[0.1,0.2]" */
    String embed(final String text) {
        final var body = json.createObjectNode()
                .put("model", properties.embeddingModel())
                .put("input", text)
                .put("dimensions", DIMENSIONS);
        body.putObject("provider").put("data_collection", "deny");
        final var vector = api.post("/embeddings", body).path("data").path(0).path("embedding");
        if (vector.size() != DIMENSIONS) {
            throw new TaggingException("Expected " + DIMENSIONS + " numbers, got " + vector.size());
        }
        return vector.toString();
    }
}
