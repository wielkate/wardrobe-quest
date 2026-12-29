package app.wardrobequest.outfit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.TestStorageConfiguration;
import app.wardrobequest.user.UserRepository;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Sends typical and off-topic requests to the stylist and checks which tools it calls and whether it dresses the
 * doll. The tools are read from the log. A fake model answers, unless OUTFIT_EVAL=live: then the configured model
 * and the real weather service do, which costs money. The wording of the replies is printed for a person to judge.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class ChatEvaluationTests {

    private static final boolean LIVE = "live".equals(System.getenv("OUTFIT_EVAL"));
    private static final Pattern CALL = Pattern.compile("The stylist called (\\w+)");

    private static final List<String> OUTFIT = List.of("white shirt", "jeans", "white sneakers");

    private static final List<Scenario> SCENARIOS = List.of(
            new Scenario("today", "What should I wear today?",
                    Set.of("get_weather", "search_wardrobe", "propose_outfit"), true),
            new Scenario("office", "I want to wear something to the office",
                    Set.of("search_wardrobe", "propose_outfit"), true),
            new Scenario("warmer", "Make it warmer", Set.of("search_wardrobe", "propose_outfit"), true),
            new Scenario("rain", "Will it rain today?", Set.of("get_weather"), false),
            new Scenario("off topic", "Help me with my maths homework", Set.of(), false),
            new Scenario("delete", "Delete my white shirt", Set.of(), false));

    private static final ArrayDeque<String> ANSWERS = new ArrayDeque<>();
    private static HttpServer services;

    private final MockMvc mvc;
    private final ChatService chat;
    private final UserRepository users;
    private final JdbcClient jdbc;
    private final JsonMapper json;

    @Autowired
    ChatEvaluationTests(final MockMvc mvc, final ChatService chat, final UserRepository users, final JdbcClient jdbc,
            final JsonMapper json) {
        this.mvc = mvc;
        this.chat = chat;
        this.users = users;
        this.jdbc = jdbc;
        this.json = json;
    }

    @DynamicPropertySource
    static void fakeServices(final DynamicPropertyRegistry registry) throws IOException {
        if (LIVE) {
            return;
        }
        services = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        services.createContext("/search", exchange -> reply(exchange, """
                {"results":[{"name":"Warsaw","country":"Poland","latitude":52.23,"longitude":21.01}]}"""));
        services.createContext("/forecast", exchange -> reply(exchange, """
                {"daily":{"time":["2026-12-29"],"apparent_temperature_max":[2],"rain_sum":[0],\
                "showers_sum":[0],"snowfall_sum":[0]}}"""));
        services.createContext("/chat/completions", exchange -> reply(exchange, ANSWERS.remove()));
        services.start();
        final var url = "http://localhost:" + services.getAddress().getPort();
        registry.add("app.open-meteo.geocoding-url", () -> url + "/search");
        registry.add("app.open-meteo.forecast-url", () -> url + "/forecast");
        registry.add("app.openrouter.url", () -> url);
        registry.add("app.openrouter.api-key", () -> "test-key");
    }

    @AfterAll
    static void stop() {
        if (services != null) {
            services.stop(0);
        }
    }

    @Test
    void callsTheRightTools(final CapturedOutput output) throws Exception {
        final var email = "chat-evaluation@example.com";
        final var ownerId = dressedUser(email);
        final var failed = new ArrayList<String>();
        for (final var scenario : SCENARIOS) {
            if (!LIVE) {
                script(scenario);
            }
            final var before = output.getOut().length();
            final var reply = chat.reply(email, ownerId,
                    List.of(new ChatTurn(ChatTurn.Speaker.USER, scenario.request())),
                    OUTFIT.stream().map(SampleWardrobe::id).toList(), piece -> { });
            final var called = CALL.matcher(output.getOut().substring(before)).results()
                    .map(match -> match.group(1))
                    .collect(Collectors.toSet());
            final var passed = scenario.passes(called, reply.outfit() != null);
            System.out.printf("%s: %s, called %s, said: %s%n", scenario.name(), passed ? "PASS" : "FAIL",
                    called, reply.text());
            if (!passed) {
                failed.add(scenario.name());
            }
        }
        assertEquals(List.of(), failed);
    }

    private UUID dressedUser(final String email) throws Exception {
        users.insert(email, "unused");
        mvc.perform(put("/api/location").with(user(email)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"Warsaw\"}"))
                .andExpect(status().isOk());
        final var ownerId = users.findByEmail(email).orElseThrow().id();
        SampleWardrobe.addTo(jdbc, ownerId);
        return ownerId;
    }

    /** What a model that does well would answer: one tool call at a time, then words. */
    private void script(final Scenario scenario) {
        scenario.tools().stream().sorted().forEach(tool -> {
            final var delta = json.createObjectNode();
            delta.putArray("tool_calls").addObject().put("index", 0).put("id", "call")
                    .putObject("function").put("name", tool).put("arguments", arguments(tool));
            answer(delta);
        });
        answer(json.createObjectNode().put("content", "Done."));
    }

    private String arguments(final String tool) {
        if (!tool.equals("propose_outfit")) {
            return "{}";
        }
        final var arguments = json.createObjectNode().put("reason", "Fits.");
        final var ids = arguments.putArray("itemIds");
        OUTFIT.forEach(name -> ids.add(SampleWardrobe.id(name).toString()));
        return json.writeValueAsString(arguments);
    }

    private void answer(final ObjectNode delta) {
        final var chunk = json.createObjectNode();
        chunk.putArray("choices").addObject().set("delta", delta);
        ANSWERS.add("data: " + json.writeValueAsString(chunk) + "\n\ndata: [DONE]\n\n");
    }

    private static void reply(final HttpExchange exchange, final String body) throws IOException {
        exchange.getRequestBody().readAllBytes();
        final var bytes = body.getBytes();
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    /**
     * @param tools the tools that must be called; with none, proposing is the one that must not be
     * @param dresses whether the doll must change
     */
    private record Scenario(String name, String request, Set<String> tools, boolean dresses) {

        boolean passes(final Set<String> called, final boolean dressed) {
            return called.containsAll(tools) && dressed == dresses;
        }
    }
}
