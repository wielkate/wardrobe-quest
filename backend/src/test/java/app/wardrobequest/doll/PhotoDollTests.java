package app.wardrobequest.doll;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.TestStorageConfiguration;
import app.wardrobequest.generation.BackgroundRemover;
import app.wardrobequest.user.UserRepository;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class PhotoDollTests {

    private static final byte[] PHOTO = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1};

    private static HttpServer openRouter;
    private static String answer;

    @MockitoBean
    private BackgroundRemover backgroundRemover;

    private final MockMvc mvc;
    private final UserRepository users;

    @Autowired
    PhotoDollTests(final MockMvc mvc, final UserRepository users) {
        this.mvc = mvc;
        this.users = users;
    }

    @DynamicPropertySource
    static void openRouterProperties(final DynamicPropertyRegistry registry) throws IOException {
        openRouter = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        openRouter.createContext("/", exchange -> {
            exchange.getRequestBody().readAllBytes();
            final var bytes = answer.getBytes();
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        openRouter.start();
        registry.add("app.openrouter.url", () -> "http://localhost:" + openRouter.getAddress().getPort());
        registry.add("app.openrouter.api-key", () -> "test-key");
    }

    @AfterAll
    static void stop() {
        openRouter.stop(0);
    }

    /** OpenRouter and SAM both answer with the original doll on white, as a real drawing would be framed. */
    @BeforeEach
    void draws() throws IOException {
        final var doll = Files.readAllBytes(Path.of("../web/public/doll/base.png"));
        answer = "{\"data\":[{\"b64_json\":\"%s\"}]}".formatted(Base64.getEncoder().encodeToString(doll));
        Mockito.when(backgroundRemover.remove(Mockito.any(), Mockito.anyString())).thenReturn(doll);
    }

    @Test
    void drawsADollOnTheSharedCanvasThatTheUserCanChooseAndDelete() throws Exception {
        users.insert("photo@example.com", "unused");

        draw("photo@example.com", true).andExpect(status().isCreated());
        final var image = mvc.perform(get("/api/doll/photo/image").with(user("photo@example.com")))
                .andReturn().getResponse().getContentAsByteArray();
        final var doll = ImageIO.read(new ByteArrayInputStream(image));
        assertEquals(629, doll.getWidth());
        assertEquals(1800, doll.getHeight());
        assertEquals(0, doll.getRGB(0, 0) >>> 24);
        choose("photo@example.com", "PHOTO").andExpect(status().isNoContent());

        choose("photo@example.com", "BRAIDS").andExpect(status().isNoContent());
        mvc.perform(get("/api/doll/photo/image").with(user("photo@example.com")))
                .andExpect(status().isNotFound());
    }

    @Test
    void needsEveryConsent() throws Exception {
        users.insert("consent@example.com", "unused");

        draw("consent@example.com", false).andExpect(status().isBadRequest());
    }

    @Test
    void reportsARefusedPhoto() throws Exception {
        users.insert("refused@example.com", "unused");
        answer = "{\"data\":[]}";

        draw("refused@example.com", true).andExpect(status().isUnprocessableContent());
    }

    @Test
    void limitsDrawings() throws Exception {
        users.insert("limit@example.com", "unused");
        answer = "{\"data\":[]}";
        for (var i = 0; i < PhotoDollService.DRAWING_LIMIT; i++) {
            draw("limit@example.com", true);
        }

        draw("limit@example.com", true).andExpect(status().isTooManyRequests());
    }

    @Test
    void cannotChooseAPhotoDollBeforeDrawingIt() throws Exception {
        users.insert("early@example.com", "unused");

        choose("early@example.com", "PHOTO").andExpect(status().isConflict());
    }

    private ResultActions draw(final String email, final boolean adult) throws Exception {
        return mvc.perform(multipart("/api/doll/photo")
                .file(new MockMultipartFile("file", "me.jpg", "image/jpeg", PHOTO))
                .param("adult", String.valueOf(adult))
                .param("ownPhoto", "true")
                .param("consent", "true")
                .with(user(email))
                .with(csrf()));
    }

    private ResultActions choose(final String email, final String model) throws Exception {
        return mvc.perform(put("/api/doll")
                .with(user(email))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"model\":\"%s\"}".formatted(model)));
    }
}
