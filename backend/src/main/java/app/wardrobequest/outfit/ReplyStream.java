package app.wardrobequest.outfit;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Writes a chat reply to the browser line by line. */
final class ReplyStream {

    private final HttpServletResponse response;
    private final JsonMapper json;
    private boolean started;

    ReplyStream(final HttpServletResponse response, final JsonMapper json) {
        this.response = response;
        this.json = json;
    }

    boolean started() {
        return started;
    }

    void text(final String piece) {
        write(line("text").put("text", piece));
    }

    void done(final Outfit outfit) {
        final var line = line("done");
        line.set("outfit", json.valueToTree(outfit));
        write(line);
    }

    void error() {
        write(line("error"));
    }

    private ObjectNode line(final String type) {
        return json.createObjectNode().put("type", type);
    }

    private void write(final ObjectNode line) {
        try {
            if (!started) {
                response.setContentType("application/x-ndjson");
                started = true;
            }
            final var out = response.getOutputStream();
            out.write((json.writeValueAsString(line) + "\n").getBytes(StandardCharsets.UTF_8));
            out.flush();
        } catch (final IOException exception) {
            // The browser is gone, so the model is not asked any further.
            throw new UncheckedIOException(exception);
        }
    }
}
