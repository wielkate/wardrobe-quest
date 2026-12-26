package app.wardrobequest.generation;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Cuts the figure out of a drawing with SAM in ComfyUI. Nothing is redrawn. */
@Service
public final class BackgroundRemover {

    private final ComfyClient comfy;
    private final SharedFolders folders;
    private final JsonMapper json;

    BackgroundRemover(final ComfyClient comfy, final SharedFolders folders, final JsonMapper json) {
        this.comfy = comfy;
        this.folders = folders;
        this.json = json;
    }

    /** @return a PNG with a transparent background */
    public byte[] remove(final byte[] drawing, final String extension) {
        folders.requireAvailable();
        final var jobId = UUID.randomUUID().toString();
        final var prefix = SharedFolders.PREFIX + jobId;
        var finished = false;
        try {
            final var file = prefix + "-drawing." + extension;
            folders.writeInput(file, drawing);
            comfy.submit(jobId, workflow(file, prefix));
            final var cutout = folders.readOutput(comfy.await(jobId));
            finished = true;
            return cutout;
        } finally {
            if (!finished) {
                comfy.cancel(jobId);
            }
            comfy.forget(jobId);
            folders.delete(prefix);
        }
    }

    private ObjectNode workflow(final String file, final String prefix) {
        try (var stream = new ClassPathResource("comfy/sam3-cutout.json").getInputStream()) {
            final var workflow = (ObjectNode) json.readTree(stream);
            ((ObjectNode) workflow.path("drawing").path("inputs")).put("image", file);
            ((ObjectNode) workflow.path("save").path("inputs")).put("filename_prefix", prefix);
            return workflow;
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
