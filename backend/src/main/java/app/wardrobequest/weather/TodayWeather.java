package app.wardrobequest.weather;

import java.util.Optional;
import org.springframework.stereotype.Service;

/** Today's weather in a user's city, for other features. */
@Service
public final class TodayWeather {

    private final LocationRepository locations;
    private final OpenMeteoClient openMeteo;

    TodayWeather(final LocationRepository locations, final OpenMeteoClient openMeteo) {
        this.locations = locations;
        this.openMeteo = openMeteo;
    }

    /** Empty when the user has not chosen a city. */
    public Optional<DayConditions> of(final String email) {
        return locations.find(email).map(openMeteo::today);
    }
}
