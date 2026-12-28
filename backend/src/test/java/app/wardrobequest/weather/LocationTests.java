package app.wardrobequest.weather;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class LocationTests {

    private static HttpServer openMeteo;

    private final MockMvc mvc;
    private final UserRepository users;

    @Autowired
    LocationTests(final MockMvc mvc, final UserRepository users) {
        this.mvc = mvc;
        this.users = users;
    }

    @DynamicPropertySource
    static void fakeOpenMeteo(final DynamicPropertyRegistry registry) throws IOException {
        openMeteo = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        openMeteo.createContext("/search", exchange -> answer(exchange,
                exchange.getRequestURI().getQuery().contains("name=Warsaw") ? """
                        {"results":[{"name":"Warsaw","country":"Poland","latitude":52.23,"longitude":21.01}]}""" : "{}"));
        openMeteo.createContext("/forecast", exchange -> answer(exchange, """
                {"daily":{"time":["2026-12-27"],"apparent_temperature_max":[-4.5],"rain_sum":[0],\
                "showers_sum":[0],"snowfall_sum":[1.4]}}"""));
        openMeteo.start();
        final var url = "http://localhost:" + openMeteo.getAddress().getPort();
        registry.add("app.open-meteo.geocoding-url", () -> url + "/search");
        registry.add("app.open-meteo.forecast-url", () -> url + "/forecast");
    }

    @AfterAll
    static void stop() {
        openMeteo.stop(0);
    }

    @Test
    void savesTheCityAndReadsItsWeather() throws Exception {
        users.insert("city@example.com", "unused");

        choose("city@example.com", "Warsaw").andExpect(jsonPath("$.country").value("Poland"));

        mvc.perform(get("/api/location").with(user("city@example.com")))
                .andExpect(jsonPath("$.city").value("Warsaw"));
        mvc.perform(get("/api/weather").with(user("city@example.com")))
                .andExpect(jsonPath("$.season").value("WINTER"))
                .andExpect(jsonPath("$.temperature").value("COLD"))
                .andExpect(jsonPath("$.snow").value(true));
    }

    @Test
    void rejectsAnUnknownCity() throws Exception {
        users.insert("unknown@example.com", "unused");

        choose("unknown@example.com", "Nowhere").andExpect(status().isNotFound());
        mvc.perform(get("/api/location").with(user("unknown@example.com")))
                .andExpect(status().isNoContent());
    }

    @Test
    void hasNoWeatherWithoutACity() throws Exception {
        users.insert("nocity@example.com", "unused");

        mvc.perform(get("/api/weather").with(user("nocity@example.com")))
                .andExpect(status().isConflict());
    }

    private ResultActions choose(final String email, final String city) throws Exception {
        return mvc.perform(put("/api/location")
                .with(user(email))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"city\":\"%s\"}".formatted(city)));
    }

    private static void answer(final HttpExchange exchange, final String body) throws IOException {
        final var bytes = body.getBytes();
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
