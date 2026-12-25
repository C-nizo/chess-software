package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Participants;
import software.ulpgc.chess.architecture.model.Position;

import java.time.Instant;
import java.util.List;

public class GameFactory {
    public Game create(GameId id, Participants participants, Instant createdAt) {
        return restore(id, participants, createdAt, Position.starting(), List.of());
    }

    public Game restore(GameId id, Participants participants, Instant createdAt, Position initialPosition, List<Move> moves) {
        return Game.builder(id, participants, createdAt)
                .observedBy(new LegalMoveObserver())
                .startingAt(initialPosition)
                .withMoves(moves)
                .build();
    }
}
