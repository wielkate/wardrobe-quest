package app.wardrobequest.doll;

import app.wardrobequest.user.DollModel;
import app.wardrobequest.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Quest 0: the user's doll. A null model means the quest is not done. */
@RestController
@RequestMapping("/api/doll")
final class DollController {

    private final UserRepository users;

    DollController(final UserRepository users) {
        this.users = users;
    }

    @GetMapping
    DollChoice current(final Principal principal) {
        return new DollChoice(users.findByEmail(principal.getName()).orElseThrow().doll());
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void choose(final Principal principal, @Valid @RequestBody final DollChoice choice) {
        users.chooseDoll(principal.getName(), choice.model());
    }

    record DollChoice(@NotNull DollModel model) {
    }
}
