package app.wardrobequest.outfit;

import java.util.List;

/** An outfit as the model worded it. Nothing in it can be trusted before it is checked. */
record Proposal(List<String> itemIds, String reason) {
}
