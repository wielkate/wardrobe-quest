package app.wardrobequest.voice;

/** ElevenLabs did not give a usable answer. */
final class ElevenLabsException extends RuntimeException {

    ElevenLabsException(final String message) {
        super(message);
    }

    ElevenLabsException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
