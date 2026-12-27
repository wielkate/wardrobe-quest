package app.wardrobequest.tagging;

import app.wardrobequest.user.UserRepository;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/items/{id}/tags")
final class TagController {

    private final TagEditor editor;
    private final UserRepository users;

    TagController(final TagEditor editor, final UserRepository users) {
        this.editor = editor;
        this.users = users;
    }

    @GetMapping
    ResponseEntity<ItemTags> get(final Principal principal, @PathVariable final UUID id) {
        return editor.find(ownerId(principal), id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void put(final Principal principal, @PathVariable final UUID id, @Valid @RequestBody final ItemTags tags) {
        editor.update(ownerId(principal), id, tags);
    }

    private UUID ownerId(final Principal principal) {
        return users.findByEmail(principal.getName()).orElseThrow().id();
    }
}
