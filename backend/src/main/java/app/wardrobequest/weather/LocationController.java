package app.wardrobequest.weather;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The user's city and the weather there today. */
@RestController
@RequestMapping("/api")
final class LocationController {

    private static final Logger LOG = LoggerFactory.getLogger(LocationController.class);

    private final LocationRepository locations;
    private final OpenMeteoClient openMeteo;

    LocationController(final LocationRepository locations, final OpenMeteoClient openMeteo) {
        this.locations = locations;
        this.openMeteo = openMeteo;
    }

    @GetMapping("/location")
    ResponseEntity<Place> location(final Principal principal) {
        return locations.find(principal.getName())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /** Answers with the place that was found, so the user can see it is the right one. */
    @PutMapping("/location")
    Place choose(final Principal principal, @Valid @RequestBody final CityChoice choice) {
        final var place = openMeteo.findCity(choice.city().strip())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        locations.save(principal.getName(), place);
        return place;
    }

    @GetMapping("/weather")
    DayConditions weather(final Principal principal) {
        final var place = locations.find(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT));
        return openMeteo.today(place);
    }

    @ExceptionHandler
    static ProblemDetail handle(final WeatherException exception) {
        LOG.warn("The weather request failed", exception);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "The weather service is unavailable. Try later.");
    }

    record CityChoice(@NotBlank @Size(max = 100) String city) {
    }
}
