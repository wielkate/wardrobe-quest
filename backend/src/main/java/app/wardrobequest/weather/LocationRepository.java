package app.wardrobequest.weather;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class LocationRepository {

    private final JdbcClient jdbc;

    LocationRepository(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    void save(final String email, final Place place) {
        jdbc.sql("""
                        UPDATE app_user SET city = ?, city_country = ?, latitude = ?, longitude = ?
                        WHERE lower(email) = lower(?)
                        """)
                .param(place.city())
                .param(place.country())
                .param(place.latitude())
                .param(place.longitude())
                .param(email)
                .update();
    }

    Optional<Place> find(final String email) {
        return jdbc.sql("""
                        SELECT city, city_country AS country, latitude, longitude FROM app_user
                        WHERE lower(email) = lower(?) AND city IS NOT NULL
                        """)
                .param(email)
                .query(Place.class)
                .optional();
    }
}
