package app.wardrobequest.auth;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabaseConfiguration.class)
final class RegistrationTests {

    private final MockMvc mvc;

    @Autowired
    RegistrationTests(final MockMvc mvc) {
        this.mvc = mvc;
    }

    @Test
    void registersEachEmailOnce() throws Exception {
        register("new@example.com", "a-long-password").andExpect(status().isCreated());
        register("NEW@example.com", "a-long-password").andExpect(status().isConflict());
    }

    @Test
    void rejectsShortPassword() throws Exception {
        register("short@example.com", "short").andExpect(status().isBadRequest());
    }

    @Test
    void rejectsPasswordLongerThanBcryptReads() throws Exception {
        register("long@example.com", "ą".repeat(40)).andExpect(status().isBadRequest());
    }

    private ResultActions register(final String email, final String password) throws Exception {
        final var body = "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
        return mvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }
}
