package app.wardrobequest.outfit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.TestStorageConfiguration;
import app.wardrobequest.user.UserRepository;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Map;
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

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class SuggestionTests {

    private static HttpServer services;
    private static String answer;
    private static int calls;

    private final MockMvc mvc;
    private final UserRepository users;
    private final JdbcClient jdbc;
    private final JsonMapper json;

    @Autowired
    SuggestionTests(final MockMvc mvc, final UserRepository users, final JdbcClient jdbc, final JsonMapper json) {
        this.mvc = mvc;
        this.users = users;
        this.jdbc = jdbc;
        this.json = json;
    }

    @DynamicPropertySource
    static void fakeServices(final DynamicPropertyRegistry registry) throws IOException {
        services = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        services.createContext("/search", exchange -> reply(exchange, """
                {"results":[{"name":"Warsaw","country":"Poland","latitude":52.23,"longitude":21.01}]}"""));
        services.createContext("/forecast", exchange -> reply(exchange, """
                {"daily":{"time":["2026-12-27"],"apparent_temperature_max":[-4.5],"rain_sum":[0],\
                "showers_sum":[0],"snowfall_sum":[0]}}"""));
        services.createContext("/chat/completions", exchange -> {
            calls++;
            reply(exchange, answer);
        });
        services.start();
        final var url = "http://localhost:" + services.getAddress().getPort();
        registry.add("app.open-meteo.geocoding-url", () -> url + "/search");
        registry.add("app.open-meteo.forecast-url", () -> url + "/forecast");
        registry.add("app.openrouter.url", () -> url);
        registry.add("app.openrouter.api-key", () -> "test-key");
    }

    @AfterAll
    static void stop() {
        services.stop(0);
    }

    @BeforeEach
    void reset() {
        calls = 0;
    }

    @Test
    void suggestsOnlyCompleteOutfitsFromTheOwnersItems() throws Exception {
        final var mine = register("suggest@example.com");
        final var top = item(mine, "TOP");
        final var bottom = item(mine, "BOTTOM");
        final var shoes = item(mine, "SHOES");
        final var theirs = item(register("other@example.com"), "TOP");
        modelProposes("""
                {"outfits":[{"itemIds":["%s","%s","%s"],"reason":"Not yours."},\
                {"itemIds":["%s","%s"],"reason":"No shoes."},\
                {"itemIds":["%s","%s","%s"],"reason":"Warm."}]}"""
                .formatted(theirs, bottom, shoes, top, bottom, top, bottom, shoes));

        suggest("suggest@example.com")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outfits.length()").value(1))
                .andExpect(jsonPath("$.options.length()").value(3))
                .andExpect(jsonPath("$.outfits[0].reason").value("Warm."))
                .andExpect(jsonPath("$.outfits[0].items[0].id").value(top.toString()));
    }

    @Test
    void namesWhatIsMissingWithoutAskingTheModel() throws Exception {
        item(register("missing@example.com"), "TOP");

        suggest("missing@example.com")
                .andExpect(jsonPath("$.missing[0]").value("BOTTOM"))
                .andExpect(jsonPath("$.missing[1]").value("SHOES"));
        assertEquals(0, calls);
    }

    @Test
    void asksTwiceAndThenGivesUp() throws Exception {
        final var mine = register("invented@example.com");
        item(mine, "DRESS");
        item(mine, "SHOES");
        modelProposes("""
                {"outfits":[{"itemIds":["%s"],"reason":"Invented."}]}""".formatted(UUID.randomUUID()));

        suggest("invented@example.com").andExpect(status().isBadGateway());
        assertEquals(2, calls);
    }

    @Test
    void savesOnlyACompleteOutfitOfTheOwnersItems() throws Exception {
        final var mine = register("approve@example.com");
        final var dress = item(mine, "DRESS");
        final var shoes = item(mine, "SHOES");
        final var theirs = item(register("stranger@example.com"), "SHOES");

        approve("approve@example.com", dress, shoes).andExpect(status().isCreated());
        approve("approve@example.com", dress).andExpect(status().isUnprocessableContent());
        approve("approve@example.com", dress, theirs).andExpect(status().isNotFound());
        assertEquals(2, jdbc.sql("SELECT count(*) FROM outfit_item WHERE item_id IN (?, ?)")
                .param(dress)
                .param(shoes)
                .query(Integer.class)
                .single());
    }

    @Test
    void listsOnlyTheOwnersOutfitsNewestFirst() throws Exception {
        final var mine = register("list@example.com");
        final var dress = item(mine, "DRESS");
        final var shoes = item(mine, "SHOES");
        final var boots = item(mine, "SHOES");
        register("nosy@example.com");
        approve("list@example.com", dress, shoes).andExpect(status().isCreated());
        approve("list@example.com", dress, boots).andExpect(status().isCreated());

        list("list@example.com")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].items[?(@.id == '%s')]".formatted(boots)).isNotEmpty())
                .andExpect(jsonPath("$[1].items.length()").value(2))
                .andExpect(jsonPath("$[0].createdAt").isString());
        list("nosy@example.com").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void marksAnOutfitUnavailableOnceAnItemIsDeleted() throws Exception {
        final var mine = register("gone@example.com");
        final var dress = item(mine, "DRESS");
        final var shoes = item(mine, "SHOES");
        approve("gone@example.com", dress, shoes).andExpect(status().isCreated());
        list("gone@example.com").andExpect(jsonPath("$[0].available").value(true));

        jdbc.sql("DELETE FROM clothing_item WHERE id IN (?, ?)").param(dress).param(shoes).update();

        list("gone@example.com")
                .andExpect(jsonPath("$[0].available").value(false))
                .andExpect(jsonPath("$[0].items.length()").value(0));
    }

    @Test
    void deletesOnlyTheOwnersOutfit() throws Exception {
        final var mine = register("delete@example.com");
        register("thief@example.com");
        final var body = approve("delete@example.com", item(mine, "DRESS"), item(mine, "SHOES"))
                .andReturn().getResponse().getContentAsString();
        final var id = json.readTree(body).get("id").asString();

        mvc.perform(delete("/api/outfits/" + id).with(user("thief@example.com")).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/outfits/" + id).with(user("delete@example.com")).with(csrf()))
                .andExpect(status().isNoContent());
        list("delete@example.com").andExpect(jsonPath("$.length()").value(0));
    }

    private ResultActions list(final String email) throws Exception {
        return mvc.perform(get("/api/outfits").with(user(email)));
    }

    private ResultActions approve(final String email, final UUID... itemIds) throws Exception {
        return mvc.perform(post("/api/outfits").with(user(email)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("itemIds", itemIds))));
    }

    private UUID register(final String email) throws Exception {
        users.insert(email, "unused");
        mvc.perform(put("/api/location").with(user(email)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"city\":\"Warsaw\"}"))
                .andExpect(status().isOk());
        return users.findByEmail(email).orElseThrow().id();
    }

    private UUID item(final UUID ownerId, final String category) {
        return jdbc.sql("""
                        INSERT INTO clothing_item (owner_id, file_key, content_type, category)
                        VALUES (?, ?, 'image/png', ?) RETURNING id
                        """)
                .param(ownerId)
                .param(UUID.randomUUID().toString())
                .param(category)
                .query(UUID.class)
                .single();
    }

    private void modelProposes(final String content) {
        final var root = json.createObjectNode();
        root.putArray("choices").addObject().putObject("message").put("content", content);
        answer = json.writeValueAsString(root);
    }

    private ResultActions suggest(final String email) throws Exception {
        return mvc.perform(post("/api/outfits/suggestions").with(user(email)).with(csrf()));
    }

    private static void reply(final HttpExchange exchange, final String body) throws IOException {
        exchange.getRequestBody().readAllBytes();
        final var bytes = body.getBytes();
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
