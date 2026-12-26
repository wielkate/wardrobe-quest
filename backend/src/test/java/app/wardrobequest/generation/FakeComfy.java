package app.wardrobequest.generation;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Speaks enough of ComfyUI's API to run a job without a GPU. */
public final class FakeComfy implements AutoCloseable {

    public enum Mode { SUCCESS, ERROR, HANG, EMPTY_IMAGE, REJECT }

    final List<String> requests = new ArrayList<>();
    final List<String> inputsSeen = new ArrayList<>();
    public Mode mode = Mode.SUCCESS;
    JsonNode workflow;

    private final JsonMapper json = JsonMapper.builder().build();
    private final HttpServer server;
    private final Path input;
    private final Path output;
    private String jobId;

    public FakeComfy(final Path input, final Path output) throws IOException {
        this.input = input;
        this.output = output;
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    public URI url() {
        return URI.create("http://localhost:" + server.getAddress().getPort());
    }

    @Override
    public void close() {
        server.stop(0);
    }

    private void handle(final HttpExchange exchange) throws IOException {
        final var path = exchange.getRequestURI().getPath();
        final var body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        requests.add(exchange.getRequestMethod() + " " + path);
        var status = 200;
        var response = "{}";
        if (path.equals("/api/prompt")) {
            status = mode == Mode.REJECT ? 400 : 200;
            run(json.readTree(body));
        } else if (path.startsWith("/api/history/")) {
            response = history();
        } else if (path.equals("/api/queue") && exchange.getRequestMethod().equals("GET")) {
            response = "{\"queue_running\":[],\"queue_pending\":[]}";
        }
        final var bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private void run(final JsonNode request) {
        jobId = request.path("prompt_id").asString();
        workflow = request.path("prompt");
        try (var files = Files.list(input)) {
            files.forEach((final var file) -> inputsSeen.add(file.getFileName().toString()));
            write(outputName(), mode == Mode.EMPTY_IMAGE);
        } catch (final IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private String history() {
        return switch (mode) {
            case HANG -> "{}";
            case ERROR -> "{\"%s\":{\"status\":{\"status_str\":\"error\"},\"outputs\":{}}}".formatted(jobId);
            default -> "{\"%s\":{\"status\":{\"status_str\":\"success\"},\"outputs\":{\"save\":{\"images\":[{\"filename\":\"%s\"}]}}}}"
                    .formatted(jobId, outputName());
        };
    }

    private String outputName() {
        return workflow.path("save").path("inputs").path("filename_prefix").asString() + "_00001_.png";
    }

    private void write(final String name, final boolean empty) throws IOException {
        final var image = new BufferedImage(640, 1808, BufferedImage.TYPE_INT_ARGB);
        if (!empty) {
            final var graphics = image.createGraphics();
            graphics.setColor(Color.RED);
            graphics.fillRect(200, 400, 200, 300);
            graphics.dispose();
        }
        ImageIO.write(image, "png", output.resolve(name).toFile());
    }
}
