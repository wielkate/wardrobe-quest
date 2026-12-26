package app.wardrobequest.storage;

import java.util.Arrays;
import java.util.Optional;

/** Recognizes an image by its first bytes, because the client's content type can lie. */
public enum ImageType {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp");

    private static final byte[] JPEG_START = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_START = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] RIFF = {'R', 'I', 'F', 'F'};
    private static final byte[] WEBP_MARK = {'W', 'E', 'B', 'P'};

    private final String contentType;
    private final String extension;

    ImageType(final String contentType, final String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }

    public static Optional<ImageType> detect(final byte[] content) {
        if (hasAt(content, 0, JPEG_START)) {
            return Optional.of(JPEG);
        }
        if (hasAt(content, 0, PNG_START)) {
            return Optional.of(PNG);
        }
        if (hasAt(content, 0, RIFF) && hasAt(content, 8, WEBP_MARK)) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    private static boolean hasAt(final byte[] content, final int offset, final byte[] expected) {
        final var end = offset + expected.length;
        return content.length >= end && Arrays.equals(content, offset, end, expected, 0, expected.length);
    }
}
