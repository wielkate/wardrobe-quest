package app.wardrobequest.outfit;

import app.wardrobequest.openrouter.OpenRouterException;
import app.wardrobequest.openrouter.OpenRouterProperties;
import app.wardrobequest.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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

/** The chat with the stylist. The last turn is the user's new message. */
@RestController
@RequestMapping("/api/chat")
final class ChatController {

    private static final Logger LOG = LoggerFactory.getLogger(ChatController.class);

    private final ChatService chat;
    private final UserRepository users;
    private final OpenRouterProperties openRouter;

    ChatController(final ChatService chat, final UserRepository users, final OpenRouterProperties openRouter) {
        this.chat = chat;
        this.users = users;
        this.openRouter = openRouter;
    }

    @PostMapping
    ChatReply send(final Principal principal, @Valid @RequestBody final Conversation conversation) {
        if (!openRouter.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        }
        final var ownerId = users.findByEmail(principal.getName()).orElseThrow().id();
        return chat.reply(principal.getName(), ownerId, conversation.turns(), conversation.worn());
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
