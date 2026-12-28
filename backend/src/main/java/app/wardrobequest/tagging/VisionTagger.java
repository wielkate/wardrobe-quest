package app.wardrobequest.tagging;

import app.wardrobequest.openrouter.OpenRouterApi;
import app.wardrobequest.generation.ClothingCategory;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Asks a vision model to describe an item as structured output. */
@Component
final class VisionTagger {

    private static final String PROMPT = """
            The picture is a drawing of one clothing item or accessory from the category %s.
            Tag the item for a wardrobe app.
            type: a short lowercase name, such as "t-shirt" or "ankle boots".
            colors: the main color first, then only other clearly visible ones.
            material: your best guess, lowercase, or "unknown".
            pattern: lowercase, such as "solid", "striped" or "floral".
            seasons and weather: all that the item suits.
            style: one lowercase word, such as "classic" or "sporty".
            description: one or two sentences about the item and when to wear it.""";

    private final OpenRouterApi api;
    private final JsonMapper json;
    private final TaggingProperties properties;

    VisionTagger(final OpenRouterApi api, final JsonMapper json, final TaggingProperties properties) {
        this.api = api;
        this.json = json;
        this.properties = properties;
    }

    ItemTags tag(final ClothingCategory category, final byte[] png) {
        final var body = json.createObjectNode().put("model", properties.visionModel());
        final var content = body.putArray("messages").addObject().put("role", "user").putArray("content");
        content.addObject().put("type", "text").put("text", PROMPT.formatted(category.name().toLowerCase()));
        content.addObject().put("type", "image_url").putObject("image_url")
                .put("url", "data:image/png;base64," + Base64.getEncoder().encodeToString(png));
        final var format = body.putObject("response_format").put("type", "json_schema");
        format.putObject("json_schema").put("name", "item_tags").put("strict", true).set("schema", schema());
        body.putObject("provider").put("data_collection", "deny").put("require_parameters", true);
        final var answer = api.post("/chat/completions", body)
                .path("choices").path(0).path("message").path("content").asString("");
        if (answer.isEmpty()) {
            throw new TaggingException("The vision model gave no tags");
        }
        return json.readValue(answer, ItemTags.class);
    }

    private ObjectNode schema() {
        final var schema = json.createObjectNode().put("type", "object").put("additionalProperties", false);
        final var fields = schema.putObject("properties");
        fields.set("type", text());
        fields.set("colors", list(choice(ItemTags.Color.values())));
        fields.set("material", text());
        fields.set("pattern", text());
        fields.set("seasons", list(choice(Season.values())));
        fields.set("weather", list(choice(Weather.values())));
        fields.set("style", text());
        fields.set("formality", choice(ItemTags.Formality.values()));
        fields.set("description", text());
        final var required = schema.putArray("required");
        List.copyOf(fields.propertyNames()).forEach(required::add);
        return schema;
    }

    private ObjectNode text() {
        return json.createObjectNode().put("type", "string");
    }

    private ObjectNode choice(final Enum<?>[] values) {
        final var choice = text();
        final var allowed = choice.putArray("enum");
        Arrays.stream(values).map(Enum::name).forEach(allowed::add);
        return choice;
    }

    private ObjectNode list(final ObjectNode items) {
        final var list = json.createObjectNode().put("type", "array");
        list.set("items", items);
        return list;
    }
}
