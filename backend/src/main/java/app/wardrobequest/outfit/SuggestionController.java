package app.wardrobequest.outfit;

import app.wardrobequest.openrouter.OpenRouterException;
import app.wardrobequest.openrouter.OpenRouterProperties;
import app.wardrobequest.user.UserRepository;
import app.wardrobequest.weather.TodayWeather;
import app.wardrobequest.weather.WeatherException;
import java.security.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Outfit suggestions for today. A POST, because each call to the model costs money. */
@RestController
@RequestMapping("/api/outfits")
final class SuggestionController {

    private static final Logger LOG = LoggerFactory.getLogger(SuggestionController.class);

    private final SuggestionService suggestions;
    private final TodayWeather weather;
    private final UserRepository users;
    private final OpenRouterProperties openRouter;

    SuggestionController(final SuggestionService suggestions, final TodayWeather weather,
            final UserRepository users, final OpenRouterProperties openRouter) {
        this.suggestions = suggestions;
        this.weather = weather;
        this.users = users;
        this.openRouter = openRouter;
    }

    /** 409 until the user has typed a city. */
    @PostMapping("/suggestions")
    Suggestions suggest(final Principal principal) {
        if (!openRouter.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        final var day = weather.of(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT));
        return suggestions.suggest(users.findByEmail(principal.getName()).orElseThrow().id(), day);
    }

    @ExceptionHandler
    static ProblemDetail handle(final OpenRouterException exception) {
        LOG.warn("The stylist request failed", exception);
        return unavailable("The stylist is unavailable. Try later.");
    }

    @ExceptionHandler
    static ProblemDetail handle(final WeatherException exception) {
        LOG.warn("The weather request failed", exception);
        return unavailable("The weather service is unavailable. Try later.");
    }

    private static ProblemDetail unavailable(final String detail) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, detail);
    }
}
