package app.wardrobequest.weather;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Finds cities and reads today's forecast. */
@Component
@EnableConfigurationProperties(OpenMeteoProperties.class)
final class OpenMeteoClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final JsonMapper json;
    private final OpenMeteoProperties properties;

    OpenMeteoClient(final JsonMapper json, final OpenMeteoProperties properties) {
        this.json = json;
        this.properties = properties;
    }

    /** The best match for the name, or empty when there is none. */
    Optional<Place> findCity(final String name) {
        final var answer = get(properties.geocodingUrl(),
                "?count=1&language=en&format=json&name=" + URLEncoder.encode(name, StandardCharsets.UTF_8));
        final var found = answer.path("results").path(0);
        if (found.isMissingNode()) {
            return Optional.empty();
        }
        return Optional.of(new Place(found.path("name").asString(""), found.path("country").asString(""),
                number(found.path("latitude")), number(found.path("longitude"))));
    }

    /** Today where the place is, not where the server is. */
    DayConditions today(final Place place) {
        final var answer = get(properties.forecastUrl(), "?latitude=" + place.latitude()
                + "&longitude=" + place.longitude()
                + "&daily=apparent_temperature_max,rain_sum,showers_sum,snowfall_sum&timezone=auto&forecast_days=1");
        final var daily = answer.path("daily");
        final var date = daily.path("time").path(0).asString("");
        if (date.isEmpty()) {
            throw new WeatherException("The forecast has no date");
        }
        return DayConditions.of(LocalDate.parse(date), place.latitude(),
                number(daily.path("apparent_temperature_max").path(0)),
                number(daily.path("rain_sum").path(0)) + number(daily.path("showers_sum").path(0)),
                number(daily.path("snowfall_sum").path(0)));
    }

    private static double number(final JsonNode node) {
        if (!node.isNumber()) {
            throw new WeatherException("Open-Meteo left out a number");
        }
        return node.asDouble();
    }

    private JsonNode get(final URI url, final String query) {
        final var request = HttpRequest.newBuilder(URI.create(url + query)).timeout(TIMEOUT).build();
        try {
            final var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new WeatherException("Open-Meteo answered with status " + response.statusCode());
            }
            return json.readTree(response.body());
        } catch (final IOException exception) {
            throw new WeatherException("Open-Meteo cannot be reached", exception);
        } catch (final InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new WeatherException("Interrupted while waiting for Open-Meteo", exception);
        }
    }
}
