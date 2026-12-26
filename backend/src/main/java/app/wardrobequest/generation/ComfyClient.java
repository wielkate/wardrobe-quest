package app.wardrobequest.generation;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** The parts of ComfyUI's HTTP API that running one job needs. */
@Component
final class ComfyClient {

    private static final Logger LOG = LoggerFactory.getLogger(ComfyClient.class);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);
    private static final int STOP_CHECKS = 50;

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    private final JsonMapper json;
    private final String url;
    private final Duration timeout;
    private final Duration pollInterval;

    ComfyClient(final ComfyProperties properties, final JsonMapper json) {
        this.json = json;
        this.url = properties.url().toString().replaceAll("/+$", "");
        this.timeout = properties.timeout();
        this.pollInterval = properties.pollInterval();
    }

    void submit(final String jobId, final ObjectNode workflow) {
        final var body = json.createObjectNode().put("prompt_id", jobId);
        body.set("prompt", workflow);
        final var response = send(post("/api/prompt", body));
        if (response.statusCode() != 200) {
            LOG.error("ComfyUI rejected the workflow with status {}", response.statusCode());
            throw new GenerationException(GenerationException.Reason.FAILED);
        }
    }

    /** Waits for the job to finish and returns the name of the image it saved. */
    String await(final String jobId) {
        final var deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            final var result = result(jobId);
            if (result.isPresent()) {
                return result.get();
            }
            pause(pollInterval);
        }
        throw new GenerationException(GenerationException.Reason.TIMEOUT);
    }

    /** Stops the job and waits for it to leave the queue, so it writes nothing after the cleanup. */
    void cancel(final String jobId) {
        try {
            final var delete = json.createObjectNode();
            delete.putArray("delete").add(jobId);
            send(post("/api/queue", delete));
            send(post("/api/interrupt", json.createObjectNode().put("prompt_id", jobId)));
            for (var check = 0; check < STOP_CHECKS && isQueued(jobId); check++) {
                pause(pollInterval);
            }
        } catch (final RuntimeException exception) {
            LOG.warn("Could not cancel a ComfyUI job: {}", exception.getClass().getSimpleName());
        }
    }

    void forget(final String jobId) {
        try {
            final var delete = json.createObjectNode();
            delete.putArray("delete").add(jobId);
            send(post("/api/history", delete));
        } catch (final RuntimeException exception) {
            LOG.warn("Could not remove a ComfyUI history entry: {}", exception.getClass().getSimpleName());
        }
    }

    private Optional<String> result(final String jobId) {
        final var entry = read(send(get("/api/history/" + jobId))).path(jobId);
        if (entry.isMissingNode()) {
            return Optional.empty();
        }
        final var file = entry.path("outputs").path("save").path("images").path(0).path("filename").asString("");
        if ("error".equals(entry.path("status").path("status_str").asString("")) || file.isEmpty()) {
            throw new GenerationException(GenerationException.Reason.FAILED);
        }
        return Optional.of(file);
    }

    private boolean isQueued(final String jobId) {
        return send(get("/api/queue")).body().contains(jobId);
    }

    private JsonNode read(final HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw new GenerationException(GenerationException.Reason.FAILED);
        }
        return json.readTree(response.body());
    }

    private HttpRequest get(final String path) {
        return request(url, path).GET().build();
    }

    private HttpRequest post(final String path, final JsonNode body) {
        return request(url, path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
    }

    private static HttpRequest.Builder request(final String url, final String path) {
        return HttpRequest.newBuilder(URI.create(url + path)).timeout(REQUEST_TIMEOUT);
    }

    private HttpResponse<String> send(final HttpRequest request) {
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (final IOException exception) {
            throw new GenerationException(GenerationException.Reason.OFFLINE);
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new GenerationException(GenerationException.Reason.FAILED);
        }
    }

    private static void pause(final Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new GenerationException(GenerationException.Reason.FAILED);
        }
    }
}
