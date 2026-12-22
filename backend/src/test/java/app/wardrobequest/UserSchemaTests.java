package app.wardrobequest;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
@Import(TestDatabaseConfiguration.class)
final class UserSchemaTests {

    private final JdbcClient jdbc;

    @Autowired
    UserSchemaTests(final JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Test
    void emailIsUniqueRegardlessOfCase() {
        insertUser(jdbc, "kate@example.com");

        assertThrows(DuplicateKeyException.class, () -> insertUser(jdbc, "KATE@example.com"));
    }

    private static void insertUser(final JdbcClient jdbc, final String email) {
        jdbc.sql("INSERT INTO app_user (email, password_hash) VALUES (?, 'unused')")
                .param(email)
                .update();
    }
}
