package app.wardrobequest.doll;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The image model is deliberately not configurable: it must be one whose safety filter cannot be turned off. */
@ConfigurationProperties("app.openrouter")
record OpenRouterProperties(URI url, String apiKey) {

    boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
