package app.wardrobequest.generation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** ComfyUI's input and output folders. Every file of ours starts with a prefix, so it can be removed. */
@Component
final class SharedFolders {

    static final String PREFIX = "wardrobe-";

    private static final Logger LOG = LoggerFactory.getLogger(SharedFolders.class);

    private final Path input;
    private final Path output;

    SharedFolders(final ComfyProperties properties) {
        this.input = Path.of(properties.inputDir());
        this.output = Path.of(properties.outputDir());
    }

    /** Never creates the folders: a wrong path must not receive photos that nothing cleans up. */
    void requireAvailable() {
        if (!Files.isDirectory(input) || !Files.isDirectory(output)) {
            LOG.error("ComfyUI input or output folder does not exist");
            throw new GenerationException(GenerationException.Reason.OFFLINE);
        }
    }

    void writeInput(final String name, final byte[] content) {
        try {
            Files.write(input.resolve(name), content);
        } catch (final IOException exception) {
            LOG.error("Cannot write to the ComfyUI input folder: {}", exception.getClass().getSimpleName());
            throw new GenerationException(GenerationException.Reason.FAILED);
        }
    }

    byte[] readOutput(final String name) {
        try {
            return Files.readAllBytes(output.resolve(name));
        } catch (final IOException exception) {
            LOG.error("Cannot read from the ComfyUI output folder: {}", exception.getClass().getSimpleName());
            throw new GenerationException(GenerationException.Reason.FAILED);
        }
    }

    void delete(final String prefix) {
        delete(input, prefix);
        delete(output, prefix);
    }

    /** Removes what an earlier run left behind if the backend stopped during a generation. */
    @EventListener(ApplicationReadyEvent.class)
    void deleteLeftovers() {
        delete(PREFIX);
    }

    private static void delete(final Path folder, final String prefix) {
        if (!Files.isDirectory(folder)) {
            return;
        }
        try (var files = Files.newDirectoryStream(folder, prefix + "*")) {
            for (final var file : files) {
                delete(file);
            }
        } catch (final IOException exception) {
            LOG.error("Cannot list a ComfyUI folder: {}", exception.getClass().getSimpleName());
        }
    }

    private static void delete(final Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (final IOException exception) {
            LOG.error("Cannot delete {} from a ComfyUI folder", file.getFileName());
        }
    }
}
