package app.wardrobequest.openrouter;

import java.util.function.Consumer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/** Puts the pieces of a streamed answer back together into one assistant message. */
final class StreamedMessage {

    private final StringBuilder content = new StringBuilder();
    private final ArrayNode calls;
    private final ArrayNode reasoning;
    private final ObjectNode message;

    StreamedMessage(final JsonMapper json) {
        message = json.createObjectNode().put("role", "assistant");
        calls = json.createArrayNode();
        reasoning = json.createArrayNode();
    }

    /** @param onText receives each new piece of the text */
    void add(final JsonNode delta, final Consumer<String> onText) {
        final var text = delta.path("content").asString("");
        if (!text.isEmpty()) {
            content.append(text);
            onText.accept(text);
        }
        delta.path("tool_calls").forEach(this::addCall);
        delta.path("reasoning_details").forEach(this::addReasoning);
    }

    ObjectNode message() {
        message.put("content", content.toString());
        if (!calls.isEmpty()) {
            message.set("tool_calls", calls);
        }
        if (!reasoning.isEmpty()) {
            message.set("reasoning_details", reasoning);
        }
        return message;
    }

    /** A call starts with its id and name; its arguments may follow in several pieces. */
    private void addCall(final JsonNode piece) {
        final var index = piece.path("index").asInt(0);
        while (calls.size() <= index) {
            calls.addObject().put("id", "").put("type", "function")
                    .putObject("function").put("name", "").put("arguments", "");
        }
        final var call = (ObjectNode) calls.get(index);
        final var function = (ObjectNode) call.get("function");
        if (!piece.path("id").asString("").isEmpty()) {
            call.put("id", piece.path("id").asString(""));
        }
        final var name = piece.path("function").path("name").asString("");
        if (!name.isEmpty()) {
            function.put("name", name);
        }
        function.put("arguments",
                function.path("arguments").asString("") + piece.path("function").path("arguments").asString(""));
    }

    /**
     * Some models refuse a tool result unless their reasoning comes back with the call. Pieces of the same block
     * are joined.
     */
    private void addReasoning(final JsonNode piece) {
        final var last = reasoning.isEmpty() ? null : (ObjectNode) reasoning.get(reasoning.size() - 1);
        if (last == null || !last.path("type").equals(piece.path("type"))
                || !last.path("index").equals(piece.path("index"))) {
            reasoning.add(piece.deepCopy());
            return;
        }
        piece.propertyStream().forEach(field -> {
            final var key = field.getKey();
            if (key.equals("text") || key.equals("summary")) {
                last.put(key, last.path(key).asString("") + field.getValue().asString(""));
            } else if (!field.getValue().isNull()) {
                last.set(key, field.getValue());
            }
        });
    }
}
