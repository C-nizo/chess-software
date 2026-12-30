package software.ulpgc.chess.architecture.model;

import java.util.Optional;

public class Match {
    private final Session session;
    private final RoomCode code;
    private final Optional<Side> side;
    private GameState latestState;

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
        return Optional.ofNullable(latestState);
    }

    public synchronized GameState update(GameState received) {
        if (latestState == null || received.version() >= latestState.version()) latestState = received;
        return latestState;
    }

    public boolean canMoveFrom(GameState seen, Square square) {
        boolean isMyTurn = !seen.status().isFinished() && side.equals(Optional.of(seen.turn()));
        return isMyTurn && seen.board().pieceAt(square).filter(piece -> piece.side() == seen.turn()).isPresent();
    }
}
