package app.wardrobequest.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.TestStorageConfiguration;
import app.wardrobequest.generation.FakeComfy;
import app.wardrobequest.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class ItemTaggingTests {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};

    private static final String TAGS = """
            {"type":"t-shirt","colors":["NAVY","WHITE"],"material":"cotton","pattern":"striped",\
            "seasons":["SPRING","SUMMER"],"weather":["WARM","MILD"],"style":"casual","formality":"CASUAL",\
            "description":"A navy striped cotton t-shirt."}""";

    private static FakeComfy comfy;
    private static HttpServer openRouter;
    private static int openRouterStatus;

    private final MockMvc mvc;
    private final UserRepository users;
    private final JdbcClient jdbc;

    @Autowired
    ItemTaggingTests(final MockMvc mvc, final UserRepository users, final JdbcClient jdbc) {
        this.mvc = mvc;
        this.users = users;
        this.jdbc = jdbc;
    }

    @DynamicPropertySource
    static void fakeServices(final DynamicPropertyRegistry registry) throws IOException {
        final var input = Files.createTempDirectory("comfy-input");
        final var output = Files.createTempDirectory("comfy-output");
        comfy = new FakeComfy(input, output);
        registry.add("app.comfy.url", comfy::url);
        registry.add("app.comfy.input-dir", input::toString);
        registry.add("app.comfy.output-dir", output::toString);

        openRouter = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        openRouter.createContext("/chat/completions", exchange -> {
            exchange.getRequestBody().readAllBytes();
            final var content = TAGS.replace("\"", "\\\"");
            final var bytes = "{\"choices\":[{\"message\":{\"content\":\"%s\"}}]}".formatted(content).getBytes();
            exchange.sendResponseHeaders(openRouterStatus, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        openRouter.createContext("/embeddings", exchange -> {
            exchange.getRequestBody().readAllBytes();
            final var vector = String.join(",", Collections.nCopies(1536, "0.5"));
            final var bytes = "{\"data\":[{\"embedding\":[%s]}]}".formatted(vector).getBytes();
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
        comfy.close();
        openRouter.stop(0);
    }

    @BeforeEach
    void succeed() {
        comfy.mode = FakeComfy.Mode.SUCCESS;
        openRouterStatus = 200;
    }

    @Test
    void storesTagsAsColumnsWithAnEmbedding() throws Exception {
        users.insert("tags@example.com", "unused");

        final var row = uploadedRow("tags@example.com");

        assertEquals("t-shirt", row.get("type"));
        assertEquals("NAVY,WHITE", row.get("colors"));
        assertEquals("cotton", row.get("material"));
        assertEquals("striped", row.get("pattern"));
        assertEquals("SPRING,SUMMER", row.get("seasons"));
        assertEquals("WARM,MILD", row.get("weather"));
        assertEquals("casual", row.get("style"));
        assertEquals("CASUAL", row.get("formality"));
        assertEquals("A navy striped cotton t-shirt.", row.get("description"));
        assertEquals(1536, row.get("dimensions"));
    }

    @Test
    void keepsTheItemWhenTaggingFails() throws Exception {
        users.insert("untagged@example.com", "unused");
        openRouterStatus = 500;

        final var row = uploadedRow("untagged@example.com");

        assertNull(row.get("type"));
        assertNull(row.get("dimensions"));
    }

    private Map<String, Object> uploadedRow(final String email) throws Exception {
        final var file = new MockMultipartFile("file", "photo.png", "image/png", PNG);
        final var body = mvc.perform(multipart("/api/items").file(file).param("category", "TOP")
                        .with(user(email)).with(csrf()))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return jdbc.sql("""
                        SELECT type, array_to_string(colors, ',') AS colors, material, pattern,
                            array_to_string(seasons, ',') AS seasons, array_to_string(weather, ',') AS weather,
                            style, formality, description, vector_dims(embedding) AS dimensions
                        FROM clothing_item WHERE id = ?
                        """)
                .param(UUID.fromString(JsonPath.read(body, "$.id")))
                .query()
                .singleRow();
    }
}
