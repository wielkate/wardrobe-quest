package app.wardrobequest.item;

import app.wardrobequest.generation.ClothingCategory;
import app.wardrobequest.user.DollModel;
import app.wardrobequest.user.User;
import app.wardrobequest.user.UserRepository;
import java.util.Objects;
import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/items")
final class ClothingItemController {

    private final ClothingItemService items;
    private final UserRepository users;

    ClothingItemController(final ClothingItemService items, final UserRepository users) {
        this.items = items;
        this.users = users;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ItemResponse add(final Principal principal, @RequestParam final ClothingCategory category,
            @RequestParam final MultipartFile file) throws IOException {
        final var owner = owner(principal);
        // Until quest 0 has a screen, a user without a choice gets the original doll.
        final var doll = Objects.requireNonNullElse(owner.doll(), DollModel.BLONDE_WAVES);
        return new ItemResponse(items.add(owner.id(), doll, category, file.getBytes()), category);
    }

    @GetMapping
    List<ItemResponse> list(final Principal principal) {
        return items.list(ownerId(principal)).stream()
                .map(item -> new ItemResponse(item.id(), item.category()))
                .toList();
    }

    @GetMapping("/{id}/image")
    ResponseEntity<byte[]> image(final Principal principal, @PathVariable final UUID id) {
        final var item = items.get(ownerId(principal), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(item.contentType()))
                .body(items.read(item));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(final Principal principal, @PathVariable final UUID id) {
        items.delete(ownerId(principal), id);
    }

    private UUID ownerId(final Principal principal) {
        return owner(principal).id();
    }

    private User owner(final Principal principal) {
        return users.findByEmail(principal.getName()).orElseThrow();
    }

    record ItemResponse(UUID id, ClothingCategory category) {
    }
}
