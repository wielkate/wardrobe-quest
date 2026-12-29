package app.wardrobequest.outfit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.TestStorageConfiguration;
import app.wardrobequest.tagging.Season;
import app.wardrobequest.tagging.Weather;
import app.wardrobequest.user.UserRepository;
import app.wardrobequest.weather.DayConditions;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Asks for outfits for a sample wardrobe in different weather and checks the first one of each day.
 * A fake model answers, unless OUTFIT_EVAL=live: then the configured model does, which costs money.
 */
@SpringBootTest
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class OutfitEvaluationTests {

    private static final boolean LIVE = "live".equals(System.getenv("OUTFIT_EVAL"));

    private static final List<Item> WARDROBE = List.of(
            new Item("white shirt", "TOP", "SPRING,AUTUMN,WINTER", "WARM,MILD,COLD"),
            new Item("tank top", "TOP", "SUMMER", "HOT,WARM"),
            new Item("wool sweater", "TOP", "AUTUMN,WINTER", "COLD"),
            new Item("jeans", "BOTTOM", "SPRING,AUTUMN,WINTER", "WARM,MILD,COLD"),
            new Item("shorts", "BOTTOM", "SUMMER", "HOT"),
            new Item("linen dress", "DRESS", "SUMMER", "HOT,WARM"),
            new Item("white sneakers", "SHOES", "SPRING,SUMMER,AUTUMN", "HOT,WARM,MILD"),
            new Item("sandals", "SHOES", "SUMMER", "HOT,WARM"),
            new Item("waterproof ankle boots", "SHOES", "SPRING,AUTUMN,WINTER", "MILD,COLD,RAIN"),
            new Item("snow boots", "SHOES", "WINTER", "COLD,SNOW"),
            new Item("rain jacket", "OUTERWEAR", "SPRING,AUTUMN", "MILD,RAIN"),
            new Item("winter parka", "OUTERWEAR", "WINTER", "COLD,SNOW"),
            // No temperature tags, so the filter keeps it on a hot day and the model has to leave it out.
            new Item("thick denim jacket", "OUTERWEAR", "SPRING,SUMMER", ""));

    private static final List<Scenario> SCENARIOS = List.of(
            new Scenario("rainy autumn day", new DayConditions(Season.AUTUMN, Weather.MILD, true, false),
                    Set.of("rain jacket", "waterproof ankle boots"), Set.of(),
                    List.of("white shirt", "jeans", "waterproof ankle boots", "rain jacket")),
            new Scenario("hot summer day", new DayConditions(Season.SUMMER, Weather.HOT, false, false),
                    Set.of(), Set.of("thick denim jacket"),
                    List.of("linen dress", "sandals")),
            new Scenario("snowy winter day", new DayConditions(Season.WINTER, Weather.COLD, false, true),
                    Set.of("winter parka", "snow boots"), Set.of(),
                    List.of("wool sweater", "jeans", "snow boots", "winter parka")),
            new Scenario("mild dry spring day", new DayConditions(Season.SPRING, Weather.MILD, false, false),
                    Set.of(), Set.of("rain jacket"),
                    List.of("white shirt", "jeans", "white sneakers")));

    private static HttpServer model;
    private static String answer;

    private final SuggestionService suggestions;
    private final UserRepository users;
    private final JdbcClient jdbc;
    private final JsonMapper json;

    @Autowired
    OutfitEvaluationTests(final SuggestionService suggestions, final UserRepository users, final JdbcClient jdbc,
            final JsonMapper json) {
        this.suggestions = suggestions;
        this.users = users;
        this.jdbc = jdbc;
        this.json = json;
    }

    @DynamicPropertySource
    static void fakeModel(final DynamicPropertyRegistry registry) throws IOException {
        if (LIVE) {
            return;
        }
        model = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        model.createContext("/chat/completions", exchange -> {
            exchange.getRequestBody().readAllBytes();
            final var bytes = answer.getBytes();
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
        if (model != null) {
            model.stop(0);
        }
    }

    @Test
    void dressesForTheWeather() {
        final var ownerId = wardrobe();
        final var failed = new ArrayList<String>();
        for (final var scenario : SCENARIOS) {
            answer = fakeAnswer(scenario.example());
            final var start = System.nanoTime();
            final var worn = suggestions.suggest(ownerId, scenario.day()).outfits().getFirst().items().stream()
                    .map(piece -> name(piece.id()))
                    .toList();
            final var passed = scenario.passes(worn);
            System.out.printf("%s: %s in %.1f s, wearing %s%n", scenario.name(), passed ? "PASS" : "FAIL",
                    (System.nanoTime() - start) / 1e9, worn);
            if (!passed) {
                failed.add(scenario.name());
            }
        }
        assertEquals(List.of(), failed);
    }

    private UUID wardrobe() {
        users.insert("evaluation@example.com", "unused");
        final var ownerId = users.findByEmail("evaluation@example.com").orElseThrow().id();
        WARDROBE.forEach(item -> jdbc.sql("""
                        INSERT INTO clothing_item
                            (id, owner_id, file_key, content_type, category, type, seasons, weather, description)
                        VALUES (?, ?, ?, 'image/png', ?, ?, string_to_array(?, ','), string_to_array(?, ','), ?)
                        """)
                .params(item.id(), ownerId, item.id().toString(), item.category(), item.name(), item.seasons(),
                        item.weather(), "A " + item.name() + ".")
                .update());
        return ownerId;
    }

    private String fakeAnswer(final List<String> names) {
        final var proposals = json.createObjectNode();
        final var outfit = proposals.putArray("outfits").addObject().put("reason", "Fits the day.");
        final var ids = outfit.putArray("itemIds");
        names.forEach(name -> ids.add(id(name).toString()));
        final var root = json.createObjectNode();
        root.putArray("choices").addObject().putObject("message").put("content", json.writeValueAsString(proposals));
        return json.writeValueAsString(root);
    }

    private static UUID id(final String name) {
        return UUID.nameUUIDFromBytes(name.getBytes());
    }

    private static String name(final UUID id) {
        return WARDROBE.stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow().name();
    }

    private record Item(String name, String category, String seasons, String weather) {

        UUID id() {
            return OutfitEvaluationTests.id(name);
        }
    }

    /** @param example an outfit that passes, which the fake model answers with */
    private record Scenario(String name, DayConditions day, Set<String> required, Set<String> forbidden,
            List<String> example) {

        boolean passes(final List<String> worn) {
            return worn.containsAll(required) && worn.stream().noneMatch(forbidden::contains);
        }
    }
}
