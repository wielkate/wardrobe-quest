package app.wardrobequest.weather;

import app.wardrobequest.tagging.Season;
import app.wardrobequest.tagging.Weather;
import java.time.LocalDate;

/** What a day is like, in the same words as the item tags. */
public record DayConditions(Season season, Weather temperature, boolean rain, boolean snow) {

    private static final double HOT_FROM = 27;
    private static final double WARM_FROM = 19;
    private static final double MILD_FROM = 10;
    private static final double RAIN_FROM_MM = 1;

    /** @param feelsLike the highest apparent temperature of the day, in Celsius */
    static DayConditions of(final LocalDate date, final double latitude, final double feelsLike,
            final double rainMm, final double snowfallCm) {
        return new DayConditions(season(date, latitude), temperature(feelsLike),
                rainMm >= RAIN_FROM_MM, snowfallCm > 0);
    }

    private static Season season(final LocalDate date, final double latitude) {
        // The southern hemisphere is half a year ahead.
        final var month = latitude < 0 ? date.getMonth().plus(6) : date.getMonth();
        return switch (month) {
            case MARCH, APRIL, MAY -> Season.SPRING;
            case JUNE, JULY, AUGUST -> Season.SUMMER;
            case SEPTEMBER, OCTOBER, NOVEMBER -> Season.AUTUMN;
            case DECEMBER, JANUARY, FEBRUARY -> Season.WINTER;
        };
    }

    private static Weather temperature(final double feelsLike) {
        if (feelsLike >= HOT_FROM) {
            return Weather.HOT;
        }
        if (feelsLike >= WARM_FROM) {
            return Weather.WARM;
        }
        return feelsLike >= MILD_FROM ? Weather.MILD : Weather.COLD;
    }
}
