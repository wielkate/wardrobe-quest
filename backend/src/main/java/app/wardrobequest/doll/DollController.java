package app.wardrobequest.doll;

import app.wardrobequest.user.DollModel;
import app.wardrobequest.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.io.IOException;
import java.security.Principal;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Quest 0: the user's doll. A null model means the quest is not done. */
@RestController
@RequestMapping("/api/doll")
final class DollController {

    private final UserRepository users;
    private final PhotoDollService photoDolls;

    DollController(final UserRepository users, final PhotoDollService photoDolls) {
        this.users = users;
        this.photoDolls = photoDolls;
    }

    @GetMapping
    DollState current(final Principal principal) {
        final var user = users.findByEmail(principal.getName()).orElseThrow();
        return new DollState(user.doll(), user.photoDollKey() != null, photoDolls.isAvailable());
    }

    /** Choosing a ready-made doll deletes the user's own. */
    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void choose(final Principal principal, @Valid @RequestBody final DollChoice choice) {
        final var email = principal.getName();
        if (choice.model() != DollModel.PHOTO) {
            photoDolls.delete(email);
        } else if (users.findByEmail(email).orElseThrow().photoDollKey() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        users.chooseDoll(email, choice.model());
    }

    @PostMapping("/photo")
    @ResponseStatus(HttpStatus.CREATED)
    void draw(final Principal principal, @RequestParam final boolean adult, @RequestParam final boolean ownPhoto,
            @RequestParam final boolean consent, @RequestParam final MultipartFile file) throws IOException {
        if (!(adult && ownPhoto && consent)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        photoDolls.draw(principal.getName(), file.getBytes());
    }

    @GetMapping("/photo/image")
    ResponseEntity<byte[]> image(final Principal principal) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG)
                .body(photoDolls.read(principal.getName()));
    }

    @ExceptionHandler
    static ProblemDetail handle(final PhotoDollException exception) {
        return ProblemDetail.forStatusAndDetail(exception.reason().status(), exception.getMessage());
    }

    record DollChoice(@NotNull DollModel model) {
    }

    record DollState(DollModel model, boolean photoDoll, boolean photoAvailable) {
    }
}
