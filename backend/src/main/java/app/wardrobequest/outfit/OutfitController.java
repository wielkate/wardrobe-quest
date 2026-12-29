package app.wardrobequest.outfit;

import app.wardrobequest.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Saves the outfit the user approved, which may differ from the one that was suggested, lists and deletes them. */
@RestController
@RequestMapping("/api/outfits")
final class OutfitController {

    private final CandidateRepository candidates;
    private final OutfitRepository outfits;
    private final UserRepository users;

    OutfitController(final CandidateRepository candidates, final OutfitRepository outfits,
            final UserRepository users) {
        this.candidates = candidates;
        this.outfits = outfits;
        this.users = users;
    }

    @GetMapping
    List<SavedOutfit> list(final Principal principal) {
        return outfits.findAll(users.findByEmail(principal.getName()).orElseThrow().id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedOutfit save(final Principal principal, @Valid @RequestBody final Approval approval) {
        final var ownerId = users.findByEmail(principal.getName()).orElseThrow().id();
        requireComplete(approval.itemIds(), candidates.findAll(ownerId));
        return new CreatedOutfit(outfits.insert(ownerId, approval.itemIds()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(final Principal principal, @PathVariable final UUID id) {
        final var ownerId = users.findByEmail(principal.getName()).orElseThrow().id();
        if (!outfits.delete(ownerId, id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private static void requireComplete(final List<UUID> itemIds, final List<Candidate> owned) {
        final Map<UUID, Candidate> known = owned.stream()
                .collect(Collectors.toMap(Candidate::id, Function.identity()));
        if (!known.keySet().containsAll(itemIds)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        final var categories = itemIds.stream().map(id -> known.get(id).category()).toList();
        if (itemIds.stream().distinct().count() != itemIds.size() || !OutfitRules.isComplete(categories)) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT);
        }
    }

    record Approval(@NotEmpty @Size(max = 20) List<@NotNull UUID> itemIds) {
    }

    record CreatedOutfit(UUID id) {
    }
}
