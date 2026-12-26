package app.wardrobequest.generation;

import app.wardrobequest.user.DollModel;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Turns a photo of a clothing item into a layer for the doll. The photo exists only in memory and in
 * ComfyUI's input folder, from which it is deleted whether generation succeeds or not.
 */
@Service
public final class ClothingGenerator {

    private final ComfyClient comfy;
    private final Workflow workflow;
    private final SharedFolders folders;
    private final DollCanvas canvas;

    ClothingGenerator(final ComfyClient comfy, final Workflow workflow, final SharedFolders folders,
            final DollCanvas canvas) {
        this.comfy = comfy;
        this.workflow = workflow;
        this.folders = folders;
        this.canvas = canvas;
    }

    /** @param extension the photo's file type, such as "jpg" */
    public byte[] generate(final DollModel doll, final ClothingCategory category, final byte[] photo, final String extension) {
        folders.requireAvailable();
        final var jobId = UUID.randomUUID().toString();
        final var prefix = SharedFolders.PREFIX + jobId;
        final var reference = canvas.reference(doll);
        var finished = false;
        try {
            final var job = new Workflow.Job(prefix + "-doll.png", prefix + "-photo." + extension,
                    category.prompt(), category.segmentPrompt(),
                    reference.width(), reference.height(), prefix);
            folders.writeInput(job.dollFile(), reference.png());
            folders.writeInput(job.photoFile(), photo);
            comfy.submit(jobId, workflow.build(job));
            final var layer = canvas.toLayer(doll, folders.readOutput(comfy.await(jobId)));
            finished = true;
            return layer;
        } finally {
            if (!finished) {
                comfy.cancel(jobId);
            }
            comfy.forget(jobId);
            folders.delete(prefix);
        }
    }
}
