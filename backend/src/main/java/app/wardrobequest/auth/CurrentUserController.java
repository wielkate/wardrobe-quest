package app.wardrobequest.auth;

import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
final class CurrentUserController {

    @GetMapping("/api/auth/me")
    static CurrentUser me(final Principal principal) {
        return new CurrentUser(principal.getName());
    }

    record CurrentUser(String email) {
    }
}
