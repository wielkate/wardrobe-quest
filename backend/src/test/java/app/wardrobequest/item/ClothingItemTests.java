package app.wardrobequest.item;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.TestStorageConfiguration;
import app.wardrobequest.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class ClothingItemTests {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};

    private final MockMvc mvc;
    private final UserRepository users;

    @Autowired
    ClothingItemTests(final MockMvc mvc, final UserRepository users) {
        this.mvc = mvc;
        this.users = users;
    }

    @Test
    void ownerCanUploadViewAndDelete() throws Exception {
        users.insert("owner@example.com", "unused");
        final var id = uploadedId("owner@example.com");

        mvc.perform(get("/api/items/{id}/image", id).with(user("owner@example.com")))
                .andExpect(status().isOk())
                .andExpect(result -> assertArrayEquals(PNG, result.getResponse().getContentAsByteArray()));
        mvc.perform(delete("/api/items/{id}", id).with(user("owner@example.com")).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/items/{id}/image", id).with(user("owner@example.com")))
                .andExpect(status().isNotFound());
    }

    @Test
    void anotherUserCannotSeeOrDeleteTheItem() throws Exception {
        users.insert("first@example.com", "unused");
        users.insert("second@example.com", "unused");
        final var id = uploadedId("first@example.com");

        mvc.perform(get("/api/items").with(user("second@example.com")))
                .andExpect(content().json("[]"));
        mvc.perform(get("/api/items/{id}/image", id).with(user("second@example.com")))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/items/{id}", id).with(user("second@example.com")).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/items").with(user("first@example.com")))
                .andExpect(jsonPath("$[0].id").value(id));
    }

    @Test
    void rejectsFileThatIsNotAnImage() throws Exception {
        users.insert("text@example.com", "unused");

        upload("text@example.com", "<script></script>".getBytes()).andExpect(status().isUnsupportedMediaType());
    }

    private String uploadedId(final String email) throws Exception {
        final var body = upload(email, PNG)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions upload(final String email, final byte[] bytes) throws Exception {
        final var file = new MockMultipartFile("file", "photo.png", "image/png", bytes);
        return mvc.perform(multipart("/api/items").file(file).with(user(email)).with(csrf()));
    }
}
