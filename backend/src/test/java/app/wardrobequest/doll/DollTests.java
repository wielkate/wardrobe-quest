package app.wardrobequest.doll;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.TestStorageConfiguration;
import app.wardrobequest.user.UserRepository;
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
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class DollTests {

    private final MockMvc mvc;
    private final UserRepository users;

    @Autowired
    DollTests(final MockMvc mvc, final UserRepository users) {
        this.mvc = mvc;
        this.users = users;
    }

    @Test
    void aNewUserHasNoDollUntilChoosingOne() throws Exception {
        users.insert("doll@example.com", "unused");

        expectDoll("doll@example.com", "{\"model\":null,\"photoDoll\":false}");
        choose("doll@example.com", "BRAIDS").andExpect(status().isNoContent());
        expectDoll("doll@example.com", "{\"model\":\"BRAIDS\"}");
    }

    @Test
    void rejectsAnUnknownModel() throws Exception {
        users.insert("unknown@example.com", "unused");

        choose("unknown@example.com", "ROBOT").andExpect(status().isBadRequest());
    }

    private void expectDoll(final String email, final String json) throws Exception {
        mvc.perform(get("/api/doll").with(user(email))).andExpect(content().json(json));
    }

    private ResultActions choose(final String email, final String model) throws Exception {
        return mvc.perform(put("/api/doll")
                .with(user(email))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"model\":\"%s\"}".formatted(model)));
    }
}
