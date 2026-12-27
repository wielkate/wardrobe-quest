package app.wardrobequest.openrouter;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Where OpenRouter is and how to sign in. Without a key, the features that need it are off. */
@ConfigurationProperties("app.openrouter")
public record OpenRouterProperties(URI url, String apiKey) {

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
