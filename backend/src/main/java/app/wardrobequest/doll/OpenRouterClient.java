package app.wardrobequest.doll;

import app.wardrobequest.openrouter.OpenRouterProperties;
import app.wardrobequest.storage.ImageType;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

/**
 * Asks Google's image model, through OpenRouter, to draw a doll that looks like the person in a photo.
 * The model is deliberately not configurable: it must be one whose safety filter cannot be turned off.
 */
@Component
@EnableConfigurationProperties(OpenRouterProperties.class)
final class OpenRouterClient {

    private static final Logger LOG = LoggerFactory.getLogger(OpenRouterClient.class);
    private static final String MODEL = "google/gemini-3.1-flash-image";
    private static final Duration TIMEOUT = Duration.ofSeconds(120);
    private static final String PROMPT = """
            Image 1 is a doll from a 2D dress-up game. Image 2 is a photo of the player.
            Draw the player as a doll in exactly the art style of image 1: the same outlines and shading.
            Copy the player's face, hair and skin tone from image 2.
            Keep the pose, proportions, size and position of image 1.
            The doll wears a plain fitted beige tank top and plain beige mid-thigh shorts, and is barefoot.
            Plain white background, no text, nothing else.
            Draw nothing and answer in words only if image 2 does not show exactly one person,
            or if that person could be younger than 18.""";

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final JsonMapper json;
    private final OpenRouterProperties properties;

    OpenRouterClient(final JsonMapper json, final OpenRouterProperties properties) {
        this.json = json;
        this.properties = properties;
    }

    byte[] draw(final byte[] dollPng, final byte[] photo, final ImageType photoType) {
        final var body = json.createObjectNode()
                .put("model", MODEL)
                .put("prompt", PROMPT)
                .put("aspect_ratio", "9:16")
                .put("resolution", "2K");
        final var references = body.putArray("input_references");
        addImage(references, ImageType.PNG, dollPng);
        addImage(references, photoType, photo);
        final var provider = body.putObject("provider").put("data_collection", "deny");
        provider.putArray("only").add("google-ai-studio").add("google-vertex");
        return image(send(json.writeValueAsString(body)));
    }

    private static void addImage(final ArrayNode references, final ImageType type, final byte[] content) {
        final var url = "data:" + type.contentType() + ";base64," + Base64.getEncoder().encodeToString(content);
        references.addObject().put("type", "image_url").putObject("image_url").put("url", url);
    }

    private HttpResponse<String> send(final String body) {
        final var base = properties.url().toString().replaceAll("/+$", "");
        final var request = HttpRequest.newBuilder(URI.create(base + "/images"))
                .timeout(TIMEOUT)
                .header("Authorization", "Bearer " + properties.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try {
            return http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (final IOException exception) {
            throw new PhotoDollException(PhotoDollException.Reason.UNAVAILABLE);
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new PhotoDollException(PhotoDollException.Reason.UNAVAILABLE);
        }
    }

    private byte[] image(final HttpResponse<String> response) {
        final var status = response.statusCode();
        if (status != 200) {
            // The body can echo the request, so only the status is logged.
            LOG.error("OpenRouter answered with status {}", status);
            throw new PhotoDollException(status == 400 || status == 403
                    ? PhotoDollException.Reason.REFUSED
                    : PhotoDollException.Reason.UNAVAILABLE);
        }
        final var encoded = json.readTree(response.body()).path("data").path(0).path("b64_json").asString("");
        if (encoded.isEmpty()) {
            throw new PhotoDollException(PhotoDollException.Reason.REFUSED);
        }
        return Base64.getDecoder().decode(encoded);
    }
}
