package app.wardrobequest.item;

import static org.junit.jupiter.api.Assertions.assertFalse;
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
import app.wardrobequest.generation.FakeComfy;
import app.wardrobequest.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// No key, so a developer's own OPENROUTER_API_KEY is never used by tests.
@SpringBootTest(properties = "app.openrouter.api-key=")
@AutoConfigureMockMvc
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class ClothingItemTests {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};

    private static FakeComfy comfy;

    private final MockMvc mvc;
    private final UserRepository users;

    @Autowired
    ClothingItemTests(final MockMvc mvc, final UserRepository users) {
        this.mvc = mvc;
        this.users = users;
    }

    @DynamicPropertySource
    static void comfyProperties(final DynamicPropertyRegistry registry) throws IOException {
        final var input = Files.createTempDirectory("comfy-input");
        final var output = Files.createTempDirectory("comfy-output");
        comfy = new FakeComfy(input, output);
        registry.add("app.comfy.url", comfy::url);
        registry.add("app.comfy.input-dir", input::toString);
        registry.add("app.comfy.output-dir", output::toString);
    }

    @AfterAll
    static void stopComfy() {
        comfy.close();
    }

    @BeforeEach
    void succeed() {
        comfy.mode = FakeComfy.Mode.SUCCESS;
    }

    @Test
    void savesTheGeneratedLayerAndNotThePhoto() throws Exception {
        users.insert("privacy@example.com", "unused");
        final var id = uploadedId("privacy@example.com");

        final var stored = mvc.perform(get("/api/items/{id}/image", id).with(user("privacy@example.com")))
                .andExpect(content().contentType("image/png"))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        assertFalse(Arrays.equals(PNG, stored));
        mvc.perform(get("/api/items").with(user("privacy@example.com")))
                .andExpect(jsonPath("$[0].category").value("TOP"));
    }

    @Test
    void savesNothingWhenGenerationFails() throws Exception {
        users.insert("failure@example.com", "unused");
        comfy.mode = FakeComfy.Mode.ERROR;

        upload("failure@example.com", PNG)
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("The item could not be generated. Try another photo."));
        mvc.perform(get("/api/items").with(user("failure@example.com")))
                .andExpect(content().json("[]"));
    }

    @Test
    void ownerCanUploadViewAndDelete() throws Exception {
        users.insert("owner@example.com", "unused");
        final var id = uploadedId("owner@example.com");

        mvc.perform(get("/api/items/{id}/image", id).with(user("owner@example.com")))
                .andExpect(status().isOk());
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
        return mvc.perform(multipart("/api/items").file(file).param("category", "TOP").with(user(email)).with(csrf()));
    }
}
