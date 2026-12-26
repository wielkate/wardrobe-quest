package app.wardrobequest.tagging;

/** Tagging failed. The message is only logged, so it must not echo a request or a response. */
final class TaggingException extends RuntimeException {

    TaggingException(final String message) {
        super(message);
    }

    TaggingException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
