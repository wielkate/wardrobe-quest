package app.wardrobequest.openrouter;

/** A call to OpenRouter failed. The message is only logged, so it must not echo a request or a response. */
public final class OpenRouterException extends RuntimeException {

    public OpenRouterException(final String message) {
        super(message);
    }

    public OpenRouterException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
