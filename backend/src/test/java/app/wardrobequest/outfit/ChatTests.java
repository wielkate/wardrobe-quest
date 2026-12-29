package app.wardrobequest.outfit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.TestStorageConfiguration;
import app.wardrobequest.user.UserRepository;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class ChatTests {

    private static final ArrayDeque<String> ANSWERS = new ArrayDeque<>();
    private static final List<String> REQUESTS = new ArrayList<>();
    private static HttpServer model;

    private final MockMvc mvc;
    private final UserRepository users;
    private final JdbcClient jdbc;
    private final JsonMapper json;

    @Autowired
    ChatTests(final MockMvc mvc, final UserRepository users, final JdbcClient jdbc, final JsonMapper json) {
        this.mvc = mvc;
        this.users = users;
        this.jdbc = jdbc;
        this.json = json;
    }

    @DynamicPropertySource
    static void fakeModel(final DynamicPropertyRegistry registry) throws IOException {
        model = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        model.createContext("/chat/completions", exchange -> {
            REQUESTS.add(new String(exchange.getRequestBody().readAllBytes()));
            final var bytes = ANSWERS.remove().getBytes();
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        model.start();
        registry.add("app.openrouter.url", () -> "http://localhost:" + model.getAddress().getPort());
        registry.add("app.openrouter.api-key", () -> "test-key");
    }

    @AfterAll
    static void stop() {
        model.stop(0);
    }

    @BeforeEach
    void reset() {
        ANSWERS.clear();
        REQUESTS.clear();
    }

    @Test
    void runsTheToolsAndReturnsTheOutfit() throws Exception {
        final var mine = register("chat@example.com");
        final var dress = item(mine, "DRESS");
        final var shoes = item(mine, "SHOES");
        calls("search_wardrobe", "{}");
        calls("propose_outfit", "{\"itemIds\":[\"%s\",\"%s\"],\"reason\":\"Smart.\"}".formatted(dress, shoes));
        says("Try the dress.");

        send("chat@example.com", "Something for the office")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Try the dress."))
                .andExpect(jsonPath("$.outfit.items.length()").value(2));
        assertTrue(REQUESTS.get(1).contains(dress.toString()));
    }

    @Test
    void doesNotWearSomeoneElsesItems() throws Exception {
        register("honest@example.com");
        final var theirs = register("victim@example.com");
        calls("propose_outfit", "{\"itemIds\":[\"%s\",\"%s\"],\"reason\":\"Theirs.\"}"
                .formatted(item(theirs, "DRESS"), item(theirs, "SHOES")));
        says("I could not find an outfit.");

        send("honest@example.com", "Dress me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outfit").isEmpty());
        assertTrue(REQUESTS.get(1).contains("Rejected"));
    }

    @Test
    void stopsAModelThatNeverAnswers() throws Exception {
        register("loop@example.com");
        for (var step = 0; step < 6; step++) {
            calls("search_wardrobe", "{}");
        }

        send("loop@example.com", "Hello").andExpect(status().isBadGateway());
        assertEquals(6, REQUESTS.size());
    }

    private UUID register(final String email) {
        users.insert(email, "unused");
        return users.findByEmail(email).orElseThrow().id();
    }

    private UUID item(final UUID ownerId, final String category) {
        return jdbc.sql("""
                        INSERT INTO clothing_item (owner_id, file_key, content_type, category)
                        VALUES (?, ?, 'image/png', ?) RETURNING id
                        """)
                .params(ownerId, UUID.randomUUID().toString(), category)
                .query(UUID.class)
                .single();
    }

    private void calls(final String name, final String arguments) {
        final var message = json.createObjectNode().put("role", "assistant");
        final var call = message.putArray("tool_calls").addObject().put("id", "call").put("type", "function");
        call.putObject("function").put("name", name).put("arguments", arguments);
        answers(message);
    }

    private void says(final String text) {
        answers(json.createObjectNode().put("role", "assistant").put("content", text));
    }

    private void answers(final ObjectNode message) {
        final var root = json.createObjectNode();
        root.putArray("choices").addObject().set("message", message);
        ANSWERS.add(json.writeValueAsString(root));
    }

    private ResultActions send(final String email, final String text) throws Exception {
        final var body = json.createObjectNode();
        body.putArray("turns").addObject().put("from", "USER").put("text", text);
        body.putArray("worn");
        return mvc.perform(post("/api/chat").with(user(email)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }
}
