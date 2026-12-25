package software.ulpgc.chess.architecture.model;

public record Session(SessionToken token, UserId user, PlayerId player) {
    public static Session openedBy(User user) {
        return new Session(SessionToken.random(), user.id(), user.player());
    }
}
