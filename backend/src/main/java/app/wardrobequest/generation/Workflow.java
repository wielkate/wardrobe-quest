package app.wardrobequest.generation;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Fills the API-format workflow in resources/comfy with the values of one job. */
@Component
final class Workflow {

    private static final String RESOURCE = "comfy/flux2-klein-item.json";

    private final JsonMapper json;

    Workflow(final JsonMapper json) {
        this.json = json;
    }

    ObjectNode build(final Job job) {
        final var workflow = read(json);
        inputs(workflow, "doll").put("image", job.dollFile());
        inputs(workflow, "photo").put("image", job.photoFile());
        inputs(workflow, "prompt").put("text", job.prompt());
        inputs(workflow, "segment_prompt").put("text", job.segmentPrompt());
        inputs(workflow, "noise").put("noise_seed", ThreadLocalRandom.current().nextLong(Long.MAX_VALUE));
        inputs(workflow, "latent").put("width", job.width()).put("height", job.height());
        inputs(workflow, "scheduler").put("width", job.width()).put("height", job.height());
        inputs(workflow, "save").put("filename_prefix", job.outputPrefix());
        return workflow;
    }

    private static ObjectNode read(final JsonMapper json) {
        try (var stream = new ClassPathResource(RESOURCE).getInputStream()) {
            return (ObjectNode) json.readTree(stream);
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static ObjectNode inputs(final ObjectNode workflow, final String node) {
        return (ObjectNode) workflow.path(node).path("inputs");
    }

    record Job(String dollFile, String photoFile, String prompt, String segmentPrompt, int width, int height,
            String outputPrefix) {
    }
}
