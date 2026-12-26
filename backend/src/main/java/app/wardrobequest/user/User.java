package app.wardrobequest.user;

import java.util.UUID;

public record User(UUID id, String email, String passwordHash, DollModel doll, String photoDollKey) {
}
