package app.wardrobequest.generation;

import static app.wardrobequest.generation.GenerationException.Reason.FAILED;
import static app.wardrobequest.generation.GenerationException.Reason.OFFLINE;
import static app.wardrobequest.generation.GenerationException.Reason.TIMEOUT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.wardrobequest.user.DollModel;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.jackson.databind.json.JsonMapper;

final class ClothingGeneratorTests {

    private static final Path DOLLS = Path.of("../web/public/doll");
    private static final byte[] PHOTO = {1, 2, 3};

    @TempDir
    Path input;

    @TempDir
    Path output;

    private FakeComfy comfy;

    @BeforeEach
    void start() throws IOException {
        comfy = new FakeComfy(input, output);
    }

    @AfterEach
    void stop() {
        comfy.close();
    }

    @Test
    void returnsALayerOfTheDollsSizeAndDeletesEveryFile() throws IOException {
        final var layer = ImageIO.read(new ByteArrayInputStream(generate(comfy.url())));

        assertEquals(629, layer.getWidth());
        assertEquals(1800, layer.getHeight());
        assertEquals(0, layer.getRGB(0, 0) >>> 24);
        assertEquals(255, layer.getRGB(300, 500) >>> 24);
        assertEquals(2, comfy.inputsSeen.size());
        assertTrue(comfy.requests.contains("POST /api/history"));
        assertNoFiles();
    }

    @ParameterizedTest
    @EnumSource(DollModel.class)
    void everyDollHasTheSameCanvas(final DollModel doll) {
        final var reference = new DollCanvas(properties(comfy.url(), input, output)).reference(doll);

        assertEquals(640, reference.width());
        assertEquals(1808, reference.height());
    }

    @Test
    void removesABackgroundAndDeletesEveryFile() {
        final var properties = properties(comfy.url(), input, output);
        final var remover = new BackgroundRemover(new ComfyClient(properties, JsonMapper.builder().build()),
                new SharedFolders(properties), JsonMapper.builder().build());

        assertTrue(remover.remove(PHOTO, "png").length > 0);
        assertEquals("person", comfy.workflow.path("segment_prompt").path("inputs").path("text").asString());
        assertNoFiles();
    }

    @Test
    void sendsTheCategoryPromptAndCanvasSize() {
        generate(comfy.url());

        assertEquals(ClothingCategory.TOP.prompt(), comfy.workflow.path("prompt").path("inputs").path("text").asString());
        assertEquals("top, shirt, sweater", comfy.workflow.path("segment_prompt").path("inputs").path("text").asString());
        assertEquals(640, comfy.workflow.path("latent").path("inputs").path("width").asInt());
        assertEquals(1808, comfy.workflow.path("latent").path("inputs").path("height").asInt());
    }

    @Test
    void reportsAFailedJobAndDeletesEveryFile() {
        comfy.mode = FakeComfy.Mode.ERROR;
        assertFails(FAILED, comfy.url());
    }

    @Test
    void reportsARejectedWorkflow() {
        comfy.mode = FakeComfy.Mode.REJECT;
        assertFails(FAILED, comfy.url());
    }

    @Test
    void reportsAnEmptyResult() {
        comfy.mode = FakeComfy.Mode.EMPTY_IMAGE;
        assertFails(FAILED, comfy.url());
    }

    @Test
    void cancelsAJobThatTakesTooLong() {
        comfy.mode = FakeComfy.Mode.HANG;

        assertFails(TIMEOUT, comfy.url());
        assertTrue(comfy.requests.contains("POST /api/interrupt"));
    }

    @Test
    void reportsThatComfyIsOfflineAndDeletesEveryFile() {
        final var url = comfy.url();
        comfy.close();

        assertFails(OFFLINE, url);
    }

    @Test
    void writesNothingWhenAFolderIsMissing() {
        final var properties = properties(comfy.url(), input, output.resolve("missing"));

        final var failure = assertThrows(GenerationException.class,
                () -> generator(properties).generate(DollModel.BLONDE_WAVES, ClothingCategory.TOP, PHOTO, "jpg"));

        assertEquals(OFFLINE, failure.reason());
        assertNoFiles();
    }

    private void assertFails(final GenerationException.Reason reason, final URI url) {
        final var failure = assertThrows(GenerationException.class, () -> generate(url));

        assertEquals(reason, failure.reason());
        assertNoFiles();
    }

    private byte[] generate(final URI url) {
        return generator(properties(url, input, output)).generate(DollModel.BLONDE_WAVES, ClothingCategory.TOP, PHOTO, "jpg");
    }

    private void assertNoFiles() {
        assertEquals(0, input.toFile().list().length);
        assertTrue(!Files.exists(output) || output.toFile().list().length == 0);
    }

    private static ComfyProperties properties(final URI url, final Path input, final Path output) {
        return new ComfyProperties(url, input.toString(), output.toString(), DOLLS.toString(), Duration.ofMillis(300), Duration.ofMillis(10));
    }

    private static ClothingGenerator generator(final ComfyProperties properties) {
        final var json = JsonMapper.builder().build();
        return new ClothingGenerator(new ComfyClient(properties, json), new Workflow(json),
                new SharedFolders(properties), new DollCanvas(properties));
    }
}
