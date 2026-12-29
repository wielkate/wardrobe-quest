package app.wardrobequest.openrouter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Sends JSON requests to OpenRouter and logs what they cost. */
@Component
public final class OpenRouterApi {

    private static final Logger LOG = LoggerFactory.getLogger(OpenRouterApi.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final Duration STREAM_TIMEOUT = Duration.ofSeconds(60);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final JsonMapper json;
    private final OpenRouterProperties properties;

    OpenRouterApi(final JsonMapper json, final OpenRouterProperties properties) {
        this.json = json;
        this.properties = properties;
    }

    public JsonNode post(final String path, final ObjectNode body) {
        final var response = send(request(path, body), HttpResponse.BodyHandlers.ofString());
        check(path, response.statusCode());
        final var answer = json.readTree(response.body());
        log(body, answer.path("usage"));
        return answer;
    }

    /**
     * Asks for the answer piece by piece.
     *
     * @param onText receives each new piece of the text
     * @return the whole assistant message
     */
    public JsonNode stream(final String path, final ObjectNode body, final Consumer<String> onText) {
        body.put("stream", true);
        final var response = send(request(path, body), HttpResponse.BodyHandlers.ofInputStream());
        try (final var stream = response.body()) {
            check(path, response.statusCode());
            // The request timeout ends with the headers, so a stalled body is closed here.
            final var guard = CompletableFuture.runAsync(() -> close(stream),
                    CompletableFuture.delayedExecutor(STREAM_TIMEOUT.toSeconds(), TimeUnit.SECONDS));
            try {
                return read(body, new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)), onText);
            } finally {
                guard.cancel(false);
            }
        } catch (final IOException exception) {
            throw new OpenRouterException("The answer of OpenRouter broke off", exception);
        }
    }

    /** Reads server-sent events up to the closing one. */
    private JsonNode read(final ObjectNode body, final BufferedReader lines, final Consumer<String> onText)
            throws IOException {
        final var message = new StreamedMessage(json);
        for (var line = lines.readLine(); line != null; line = lines.readLine()) {
            // Other lines are blank or comments that keep the connection open.
            if (!line.startsWith("data:")) {
                continue;
            }
            final var data = line.substring("data:".length()).strip();
            if (data.equals("[DONE]")) {
                return message.message();
            }
            final var chunk = json.readTree(data);
            if (chunk.has("error")) {
                throw new OpenRouterException("OpenRouter reported an error while answering");
            }
            if (chunk.path("usage").isObject()) {
                log(body, chunk.path("usage"));
            }
            message.add(chunk.path("choices").path(0).path("delta"), onText);
        }
        throw new OpenRouterException("The answer of OpenRouter ended early");
    }

    private HttpRequest request(final String path, final ObjectNode body) {
        final var base = properties.url().toString().replaceAll("/+$", "");
        return HttpRequest.newBuilder(URI.create(base + path))
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + properties.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
    }

    private static void check(final String path, final int status) {
        if (status != 200) {
            throw new OpenRouterException("OpenRouter answered " + path + " with status " + status);
        }
    }

    private static void log(final ObjectNode body, final JsonNode usage) {
        LOG.info("{} used {} tokens, cost {} USD", body.path("model").asString(""),
                usage.path("total_tokens").asInt(0), usage.path("cost").asDouble(0));
    }

    private static void close(final InputStream stream) {
        try {
            stream.close();
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private <T> HttpResponse<T> send(final HttpRequest request, final HttpResponse.BodyHandler<T> handler) {
        try {
            return http.send(request, handler);
        } catch (final IOException exception) {
            throw new OpenRouterException("OpenRouter cannot be reached", exception);
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new OpenRouterException("Interrupted while waiting for OpenRouter", exception);
        }
    }
}
