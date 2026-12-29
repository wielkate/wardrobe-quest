package app.wardrobequest.outfit;

import app.wardrobequest.weather.TodayWeather;
import app.wardrobequest.weather.WeatherException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** What the model may do in a chat. None of it saves or deletes anything. */
@Component
final class ChatTools {

    private static final Logger LOG = LoggerFactory.getLogger(ChatTools.class);

    private static final String DEFINITIONS = """
            [{"type":"function","function":{"name":"get_weather",
              "description":"Today's weather in the user's city.",
              "parameters":{"type":"object","properties":{},"additionalProperties":false}}},
             {"type":"function","function":{"name":"search_wardrobe",
              "description":"All the user's clothing items with their ids and tags.",
              "parameters":{"type":"object","properties":{},"additionalProperties":false}}},
             {"type":"function","function":{"name":"propose_outfit",
              "description":"Puts an outfit on the doll. Also use it to swap items, with the whole new outfit.",
              "parameters":{"type":"object","additionalProperties":false,"required":["itemIds","reason"],
                "properties":{"itemIds":{"type":"array","items":{"type":"string"}},"reason":{"type":"string"}}}}}]""";

    private final CandidateRepository candidates;
    private final TodayWeather weather;
    private final JsonMapper json;

    ChatTools(final CandidateRepository candidates, final TodayWeather weather, final JsonMapper json) {
        this.candidates = candidates;
        this.weather = weather;
        this.json = json;
    }

    JsonNode definitions() {
        return json.readTree(DEFINITIONS);
    }

    /** @return the text the model gets back, and the outfit when one was accepted */
    Result run(final String name, final String arguments, final String email, final UUID ownerId) {
        // Only the name is logged: the arguments quote the user's words and items.
        LOG.info("The stylist called {}", name.replaceAll("\\W", ""));
        return switch (name) {
            case "get_weather" -> new Result(weather(email), null);
            case "search_wardrobe" -> new Result(json.writeValueAsString(candidates.findAll(ownerId)), null);
            case "propose_outfit" -> propose(arguments, candidates.findAll(ownerId));
            default -> new Result("There is no such tool.", null);
        };
    }

    private String weather(final String email) {
        try {
            return weather.of(email)
                    .map(json::writeValueAsString)
                    .orElse("The user has not chosen a city.");
        } catch (final WeatherException exception) {
            LOG.warn("The weather request failed", exception);
            return "The weather service is unavailable.";
        }
    }

    private Result propose(final String arguments, final List<Candidate> owned) {
        final var valid = OutfitValidator.valid(List.of(proposal(arguments)), owned);
        return valid.isEmpty()
                ? new Result("Rejected: use only the user's ids, and make a complete outfit.", null)
                : new Result("The doll is wearing it.", valid.getFirst());
    }

    private Proposal proposal(final String arguments) {
        try {
            final var parsed = json.readTree(arguments);
            return new Proposal(parsed.path("itemIds").valueStream().map(id -> id.asString("")).toList(),
                    parsed.path("reason").asString(""));
        } catch (final JacksonException exception) {
            return new Proposal(List.of(), "");
        }
    }

    record Result(String text, Outfit outfit) {
    }
}
