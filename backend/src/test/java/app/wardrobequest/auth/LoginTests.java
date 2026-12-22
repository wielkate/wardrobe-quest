package app.wardrobequest.auth;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestDatabaseConfiguration.class)
final class LoginTests {

    private static final String PASSWORD = "a-long-password";

    private final MockMvc mvc;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    LoginTests(final MockMvc mvc, final UserRepository users, final PasswordEncoder passwordEncoder) {
        this.mvc = mvc;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Test
    void loggedInUserSeesOwnEmail() throws Exception {
        users.insert("login@example.com", passwordEncoder.encode(PASSWORD));

        final var session = (MockHttpSession) logIn("LOGIN@example.com", PASSWORD)
                .andExpect(status().isNoContent())
                .andReturn()
                .getRequest()
                .getSession();

        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("login@example.com"));
    }

    @Test
    void rejectsWrongPassword() throws Exception {
        users.insert("wrong@example.com", passwordEncoder.encode(PASSWORD));

        logIn("wrong@example.com", "not-the-password").andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousVisitorIsUnauthorized() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithoutCsrfTokenIsForbidden() throws Exception {
        mvc.perform(post("/api/auth/login").param("email", "a@example.com").param("password", PASSWORD))
                .andExpect(status().isForbidden());
    }

    private ResultActions logIn(final String email, final String password) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .with(csrf())
                .param("email", email)
                .param("password", password));
    }
}
