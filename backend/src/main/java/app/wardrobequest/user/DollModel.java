package app.wardrobequest.user;

/** A ready-made doll. All of them share one body and canvas, so clothing layers line up on each. */
public enum DollModel {
    BLONDE_WAVES("base.png"),
    RED_WAVES("models/red-waves.png"),
    BLACK_STRAIGHT("models/black-straight.png"),
    DARK_BRAID("models/dark-braid.png"),
    BRAIDS("models/braids.png");

    private final String file;

    DollModel(final String file) {
        this.file = file;
    }

    /** The image's path inside the doll folder. */
    public String file() {
        return file;
    }
}
