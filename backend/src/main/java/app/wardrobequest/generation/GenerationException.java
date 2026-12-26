package app.wardrobequest.generation;

/** Generation failed. The message is safe to show to the user. */
public final class GenerationException extends RuntimeException {

    private final Reason reason;

    GenerationException(final Reason reason) {
        super(reason.message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }

    public enum Reason {
        OFFLINE("The image generator is offline. Try again later."),
        TIMEOUT("Generating the item took too long. Try again."),
        FAILED("The item could not be generated. Try another photo.");

        private final String message;

        Reason(final String message) {
            this.message = message;
        }
    }
}
