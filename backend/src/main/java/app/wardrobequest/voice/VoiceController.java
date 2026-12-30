package app.wardrobequest.voice;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Voice for the chat: what the user said, and the stylist's reply read aloud. */
@RestController
@RequestMapping("/api/voice")
final class VoiceController {

    private static final Logger LOG = LoggerFactory.getLogger(VoiceController.class);

    private final ElevenLabsApi api;
    private final ElevenLabsProperties properties;

    VoiceController(final ElevenLabsApi api, final ElevenLabsProperties properties) {
        this.api = api;
        this.properties = properties;
    }

    @PostMapping("/transcription")
    Transcript transcribe(@RequestPart("audio") final MultipartFile audio) throws IOException {
        requireKey();
        final var type = audioType(audio.getContentType());
        if (audio.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return new Transcript(api.transcribe(audio.getBytes(), type));
    }

    @PostMapping(value = "/speech", produces = "audio/mpeg")
    byte[] speak(@Valid @RequestBody final Speech speech) {
        requireKey();
        return api.speak(speech.text());
    }

    private void requireKey() {
        if (!properties.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private static String audioType(final String contentType) {
        try {
            final var type = MediaType.parseMediaType(contentType == null ? "" : contentType);
            if (type.getType().equals("audio")) {
                return type.toString();
            }
        } catch (final InvalidMediaTypeException exception) {
            LOG.debug("Not a media type", exception);
        }
        throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @ExceptionHandler
    static ProblemDetail handle(final ElevenLabsException exception) {
        LOG.warn("The voice request failed", exception);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Voice is unavailable. Try later.");
    }

    record Transcript(String text) {
    }

    record Speech(@NotBlank @Size(max = 1000) String text) {
    }
}
