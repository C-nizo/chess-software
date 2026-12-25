package software.ulpgc.chess.architecture.model;

import java.util.Optional;

public class Match {
    private final Session session;
    private final RoomCode code;
    private final Optional<Side> side;
    private GameState latest;

    private Match(Session session, RoomCode code, Optional<Side> side) {
        this.session = session;
        this.code = code;
        this.side = side;
    }

    public static Match playing(Session session, Room room) {
        return new Match(session, room.code(), room.sideOf(session.player()));
    }

    public static Match watching(Session session, Room room) {
        return new Match(session, room.code(), Optional.empty());
    }

    public Session session() {
        return session;
    }

    public RoomCode code() {
        return code;
    }

    public Optional<Side> side() {
        return side;
    }

    public boolean isWatching() {
        return side.isEmpty();
    }

    public synchronized Optional<GameState> latest() {
        return Optional.ofNullable(latest);
    }

    public synchronized GameState update(GameState received) {
        if (latest == null || received.version() >= latest.version()) latest = received;
        return latest;
    }

    public boolean canMoveFrom(Square square) {
        return latest()
                .filter(state -> !state.status().isFinished())
                .filter(state -> side.equals(Optional.of(state.turn())))
                .flatMap(state -> state.board().pieceAt(square))
                .filter(piece -> side.equals(Optional.of(piece.side())))
                .isPresent();
    }
}
