package app.wardrobequest.doll;

import org.springframework.http.HttpStatus;

/** A photo doll could not be drawn. The message is safe to show to the user. */
final class PhotoDollException extends RuntimeException {

    private final Reason reason;

    PhotoDollException(final Reason reason) {
        super(reason.message);
        this.reason = reason;
    }

    Reason reason() {
        return reason;
    }

    enum Reason {
        UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Drawing from a photo is unavailable. Pick a ready-made doll or try later."),
        REFUSED(HttpStatus.UNPROCESSABLE_CONTENT, "This photo cannot be used. Use a clear photo of one adult: you."),
        FAILED(HttpStatus.BAD_GATEWAY, "The doll could not be drawn. Try again or use another photo."),
        LIMIT(HttpStatus.TOO_MANY_REQUESTS, "You have used all your photo drawings. Pick a ready-made doll.");

        private final HttpStatus status;
        private final String message;

        Reason(final HttpStatus status, final String message) {
            this.status = status;
            this.message = message;
        }

        HttpStatus status() {
            return status;
        }
    }
}
