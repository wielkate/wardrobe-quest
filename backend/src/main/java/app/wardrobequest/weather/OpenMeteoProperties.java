package app.wardrobequest.weather;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The free API needs no key and is for non-commercial use only. */
@ConfigurationProperties("app.open-meteo")
record OpenMeteoProperties(URI forecastUrl, URI geocodingUrl) {
}
