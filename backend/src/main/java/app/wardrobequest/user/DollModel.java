package app.wardrobequest.user;

/** A ready-made doll or the user's own. All share one body and canvas, so clothing layers line up on each. */
public enum DollModel {
    BLONDE_WAVES("base.png"),
    RED_WAVES("models/red-waves.png"),
    BLACK_STRAIGHT("models/black-straight.png"),
    DARK_BRAID("models/dark-braid.png"),
    BRAIDS("models/braids.png"),
    // Clothes are drawn on the original doll, so the user's likeness is never redrawn by the local model.
    PHOTO("base.png");

    private final String file;

    DollModel(final String file) {
        this.file = file;
    }

    /** The path, inside the doll folder, of the image that clothes are drawn on. */
    public String file() {
        return file;
    }
}
