package app.wardrobequest.user;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepository {

    private final JdbcClient jdbc;

    UserRepository(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(final String email, final String passwordHash) {
        jdbc.sql("INSERT INTO app_user (email, password_hash) VALUES (?, ?)")
                .param(email)
                .param(passwordHash)
                .update();
    }

    public void chooseDoll(final String email, final DollModel doll) {
        jdbc.sql("UPDATE app_user SET doll = ? WHERE lower(email) = lower(?)")
                .param(doll.name())
                .param(email)
                .update();
    }

    /** Counts one drawing and records the consent given for it. False when the limit is used up. */
    public boolean startPhotoDrawing(final String email, final int limit) {
        return jdbc.sql("""
                        UPDATE app_user SET photo_attempts = photo_attempts + 1, photo_consent_at = now()
                        WHERE lower(email) = lower(?) AND photo_attempts < ?
                        """)
                .param(email)
                .param(limit)
                .update() == 1;
    }

    public void savePhotoDoll(final String email, final String key) {
        jdbc.sql("UPDATE app_user SET photo_doll_key = ? WHERE lower(email) = lower(?)")
                .param(key)
                .param(email)
                .update();
    }

    public Optional<User> findByEmail(final String email) {
        return jdbc.sql("SELECT id, email, password_hash, doll, photo_doll_key FROM app_user WHERE lower(email) = lower(?)")
                .param(email)
                .query(User.class)
                .optional();
    }
}
