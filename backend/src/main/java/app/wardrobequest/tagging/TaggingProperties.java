package app.wardrobequest.tagging;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Both models can be swapped, so evaluations can compare them. */
@ConfigurationProperties("app.tagging")
record TaggingProperties(String visionModel, String embeddingModel) {
}
