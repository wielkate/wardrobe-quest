package app.wardrobequest.weather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.wardrobequest.tagging.Season;
import app.wardrobequest.tagging.Weather;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

final class DayConditionsTests {

    private static final LocalDate DECEMBER = LocalDate.of(2026, 12, 27);

    @Test
    void describesAColdSnowyDay() {
        assertEquals(new DayConditions(Season.WINTER, Weather.COLD, false, true),
                DayConditions.of(DECEMBER, 52.2, -3, 0, 2));
    }

    @Test
    void reversesSeasonsInTheSouth() {
        assertEquals(new DayConditions(Season.SUMMER, Weather.HOT, true, false),
                DayConditions.of(DECEMBER, -33.9, 30, 4, 0));
    }

    @Test
    void startsEachTemperatureBandAtItsLimit() {
        assertEquals(Weather.MILD, DayConditions.of(DECEMBER, 0, 10, 0, 0).temperature());
        assertEquals(Weather.WARM, DayConditions.of(DECEMBER, 0, 19, 0, 0).temperature());
        assertEquals(Weather.HOT, DayConditions.of(DECEMBER, 0, 27, 0, 0).temperature());
    }
}
