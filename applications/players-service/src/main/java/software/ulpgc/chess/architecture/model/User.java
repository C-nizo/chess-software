package software.ulpgc.chess.architecture.model;

public record User(UserId id, PlayerId player, PasswordHash passwordHash, boolean isActive) {
}
