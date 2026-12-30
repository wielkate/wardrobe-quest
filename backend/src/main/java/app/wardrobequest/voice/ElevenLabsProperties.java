package app.wardrobequest.voice;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Where ElevenLabs is, how to sign in and which voice speaks. Without a key, voice is off. */
@ConfigurationProperties("app.elevenlabs")
record ElevenLabsProperties(URI url, String apiKey, String voiceId, String speechModel, String transcriptionModel) {

    boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
