package app.wardrobequest.weather;

/** Open-Meteo could not be asked or gave no usable answer. */
public final class WeatherException extends RuntimeException {

    WeatherException(final String message) {
        super(message);
    }

    WeatherException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
