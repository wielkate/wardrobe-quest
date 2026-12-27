package app.wardrobequest.outfit;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The model can be swapped, so evaluations can compare models. */
@ConfigurationProperties("app.outfit")
record OutfitProperties(String model) {
}
