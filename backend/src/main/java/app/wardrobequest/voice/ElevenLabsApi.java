package app.wardrobequest.voice;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Turns speech into text and text into speech. Neither is stored or logged. */
@Component
@EnableConfigurationProperties(ElevenLabsProperties.class)
final class ElevenLabsApi {

    private static final Logger LOG = LoggerFactory.getLogger(ElevenLabsApi.class);

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final ElevenLabsProperties properties;
    private final JsonMapper json;

    ElevenLabsApi(final ElevenLabsProperties properties, final JsonMapper json) {
        this.properties = properties;
        this.json = json;
    }

    /** @param contentType a media type that has been parsed, so it cannot break the form apart */
    String transcribe(final byte[] audio, final String contentType) {
        final var boundary = UUID.randomUUID().toString();
        final var head = """
                --%s\r
                Content-Disposition: form-data; name="model_id"\r
                \r
                %s\r
                --%s\r
                Content-Disposition: form-data; name="file"; filename="speech"\r
                Content-Type: %s\r
                \r
                """.formatted(boundary, properties.transcriptionModel(), boundary, contentType);
        final var body = HttpRequest.BodyPublishers.ofByteArrays(List.of(
                head.getBytes(StandardCharsets.UTF_8),
                audio,
                "\r\n--%s--\r\n".formatted(boundary).getBytes(StandardCharsets.UTF_8)));
        final var answer = send("/speech-to-text", "multipart/form-data; boundary=" + boundary, body);
        LOG.info("{} transcribed {} bytes", properties.transcriptionModel(), audio.length);
        return json.readTree(answer).path("text").asString("").strip();
    }

    /** @return MP3 audio */
    byte[] speak(final String text) {
        final var body = json.createObjectNode().put("text", text).put("model_id", properties.speechModel());
        final var audio = send("/text-to-speech/" + properties.voiceId(), "application/json",
                HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        // Speech is paid by the character.
        LOG.info("{} spoke {} characters", properties.speechModel(), text.length());
        return audio;
    }

    private byte[] send(final String path, final String contentType, final HttpRequest.BodyPublisher body) {
        final var base = properties.url().toString().replaceAll("/+$", "");
        final var request = HttpRequest.newBuilder(URI.create(base + path))
                .timeout(TIMEOUT)
                .header("xi-api-key", properties.apiKey())
                .header("Content-Type", contentType)
                .POST(body)
                .build();
        try {
            final var response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) {
                throw new ElevenLabsException("ElevenLabs answered " + path + " with status " + response.statusCode());
            }
            return response.body();
        } catch (final IOException exception) {
            throw new ElevenLabsException("ElevenLabs could not be reached", exception);
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ElevenLabsException("The request to ElevenLabs was interrupted", exception);
        }
    }
}
