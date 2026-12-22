package app.wardrobequest.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

record RegistrationRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @Size(min = 12) String password) {

    private static final int BCRYPT_MAX_BYTES = 72;

    @AssertTrue(message = "password is too long")
    boolean isPasswordShortEnough() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= BCRYPT_MAX_BYTES;
    }
}
