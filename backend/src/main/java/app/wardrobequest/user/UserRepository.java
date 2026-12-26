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

    public Optional<User> findByEmail(final String email) {
        return jdbc.sql("SELECT id, email, password_hash, doll FROM app_user WHERE lower(email) = lower(?)")
                .param(email)
                .query(User.class)
                .optional();
    }
}
