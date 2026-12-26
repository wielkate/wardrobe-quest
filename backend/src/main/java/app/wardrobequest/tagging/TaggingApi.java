package app.wardrobequest.tagging;

import app.wardrobequest.openrouter.OpenRouterProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Sends one JSON request to OpenRouter and logs what it cost. */
@Component
final class TaggingApi {

    private static final Logger LOG = LoggerFactory.getLogger(TaggingApi.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final JsonMapper json;
    private final OpenRouterProperties properties;

    TaggingApi(final JsonMapper json, final OpenRouterProperties properties) {
        this.json = json;
        this.properties = properties;
    }

    JsonNode post(final String path, final ObjectNode body) {
        final var base = properties.url().toString().replaceAll("/+$", "");
        final var request = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + properties.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
        final var response = send(request);
        if (response.statusCode() != 200) {
            throw new TaggingException("OpenRouter answered " + path + " with status " + response.statusCode());
        }
        final var answer = json.readTree(response.body());
        final var usage = answer.path("usage");
        LOG.info("{} used {} tokens, cost {} USD", body.path("model").asString(""),
                usage.path("total_tokens").asInt(0), usage.path("cost").asDouble(0));
        return answer;
    }

    private HttpResponse<String> send(final HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (final IOException exception) {
            throw new TaggingException("OpenRouter cannot be reached", exception);
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new TaggingException("Interrupted while waiting for OpenRouter", exception);
        }
    }
}
