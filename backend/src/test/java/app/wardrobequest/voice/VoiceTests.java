package app.wardrobequest.voice;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.wardrobequest.TestDatabaseConfiguration;
import app.wardrobequest.TestStorageConfiguration;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestDatabaseConfiguration.class, TestStorageConfiguration.class})
final class VoiceTests {

    private static HttpServer elevenLabs;
    private static String request;

    private final MockMvc mvc;

    @Autowired
    VoiceTests(final MockMvc mvc) {
        this.mvc = mvc;
    }

    @DynamicPropertySource
    static void fakeElevenLabs(final DynamicPropertyRegistry registry) throws IOException {
        elevenLabs = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        elevenLabs.createContext("/speech-to-text", exchange -> reply(exchange, "{\"text\":\" Something warm \"}"));
        elevenLabs.createContext("/text-to-speech/test-voice", exchange -> reply(exchange, "mp3 bytes"));
        elevenLabs.start();
        registry.add("app.elevenlabs.url", () -> "http://localhost:" + elevenLabs.getAddress().getPort());
        registry.add("app.elevenlabs.api-key", () -> "test-key");
        registry.add("app.elevenlabs.voice-id", () -> "test-voice");
    }

    @AfterAll
    static void stop() {
        elevenLabs.stop(0);
    }

    @Test
    void writesDownWhatWasSaid() throws Exception {
        transcribe("audio/webm;codecs=opus")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Something warm"));
        assertTrue(request.contains("scribe_v2"));
        assertTrue(request.contains("spoken words"));
    }

    @Test
    void refusesWhatIsNotAudio() throws Exception {
        transcribe("image/png").andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void readsAReplyAloud() throws Exception {
        mvc.perform(post("/api/voice/speech").with(user("voice@example.com")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Try the dress.\"}"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("audio/mpeg"))
                .andExpect(content().string("mp3 bytes"));
        assertTrue(request.contains("Try the dress."));
    }

    private ResultActions transcribe(final String type) throws Exception {
        final var audio = new MockMultipartFile("audio", "speech", type, "spoken words".getBytes());
        return mvc.perform(multipart("/api/voice/transcription").file(audio)
                .with(user("voice@example.com")).with(csrf()));
    }

    private static void reply(final HttpExchange exchange, final String body) throws IOException {
        request = new String(exchange.getRequestBody().readAllBytes());
        final var bytes = body.getBytes();
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
