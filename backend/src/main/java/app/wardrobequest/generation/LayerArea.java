package app.wardrobequest.generation;

/** The part of the doll's canvas, in pixels, that a layer has to stay inside. */
record LayerArea(int left, int top, int right, int bottom) {

    int width() {
        return right - left;
    }

    int height() {
        return bottom - top;
    }
}
