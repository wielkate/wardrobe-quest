package app.wardrobequest.outfit;

import app.wardrobequest.openrouter.OpenRouterException;
import app.wardrobequest.openrouter.OpenRouterProperties;
import app.wardrobequest.user.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

/**
 * The chat with the stylist. The last turn is the user's new message. The reply is streamed as one JSON object per
 * line: the pieces of the text, then the outfit, or an error.
 */
@RestController
@RequestMapping("/api/chat")
final class ChatController {

    private static final Logger LOG = LoggerFactory.getLogger(ChatController.class);

    private final ChatService chat;
    private final UserRepository users;
    private final OpenRouterProperties openRouter;
    private final JsonMapper json;

    ChatController(final ChatService chat, final UserRepository users, final OpenRouterProperties openRouter,
            final JsonMapper json) {
        this.chat = chat;
        this.users = users;
        this.openRouter = openRouter;
        this.json = json;
    }

    @PostMapping
    void send(final Principal principal, @Valid @RequestBody final Conversation conversation,
            final HttpServletResponse response) throws IOException {
        if (!openRouter.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        final var ownerId = users.findByEmail(principal.getName()).orElseThrow().id();
        final var stream = new ReplyStream(response, json);
        try {
            final var reply = chat.reply(principal.getName(), ownerId, conversation.turns(), conversation.worn(),
                    stream::text);
            stream.done(reply.outfit());
        } catch (final OpenRouterException exception) {
            // Once a piece is sent, the status cannot change any more.
            if (!stream.started()) {
                throw exception;
            }
            LOG.warn("The chat reply broke off", exception);
            stream.error();
        }
    }

    @ExceptionHandler
    static ProblemDetail handle(final OpenRouterException exception) {
        LOG.warn("The chat request failed", exception);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "The stylist is unavailable. Try later.");
    }

    record Conversation(@NotEmpty @Size(max = 20) List<@NotNull @Valid ChatTurn> turns,
            @NotNull @Size(max = 20) List<@NotNull UUID> worn) {
    }
}
