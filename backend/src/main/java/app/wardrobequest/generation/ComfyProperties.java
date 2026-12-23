package app.wardrobequest.generation;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The folders must be the same ones ComfyUI uses, as seen from the backend. */
@ConfigurationProperties("app.comfy")
record ComfyProperties(URI url, Path inputDir, Path outputDir, Path dollBase, Duration timeout, Duration pollInterval) {
}
