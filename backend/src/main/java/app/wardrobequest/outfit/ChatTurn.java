package app.wardrobequest.outfit;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** One earlier message of the conversation. The browser keeps the history and sends it with each request. */
record ChatTurn(@NotNull Speaker from, @NotBlank @Size(max = 500) String text) {

    enum Speaker {
        USER, STYLIST
    }
}
