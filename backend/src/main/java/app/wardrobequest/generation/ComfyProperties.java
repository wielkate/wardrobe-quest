package app.wardrobequest.generation;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The folders must be the same ones ComfyUI uses, as seen from the backend. Paths are strings because
 * a web application cannot bind a relative path that starts with ".." to {@code Path}.
 */
@ConfigurationProperties("app.comfy")
record ComfyProperties(URI url, String inputDir, String outputDir, String dollBase, Duration timeout, Duration pollInterval) {
}
