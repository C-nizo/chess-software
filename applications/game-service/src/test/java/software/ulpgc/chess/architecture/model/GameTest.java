package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.domain.LegalMoveObserver;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.ChessNotation.*;
import static software.ulpgc.chess.architecture.model.board.Color.*;

class GameTest {
    private final GameId id = new GameId("room-1");
    private final PlayerId white = new PlayerId("player-white");
    private final PlayerId black = new PlayerId("player-black");
    private final Participants participants = new Participants(white, black);
    private final Instant createdAt = Instant.parse("2026-12-25T10:00:00Z");

    @Test
    void iteratesOverItsPositionsInOrder() {
        Game game = newGame().add(move("e2e4")).add(move("e7e5"));
        List<String> positions = new ArrayList<>();
        game.forEach(position -> positions.add(fen(position)));
        assertEquals(List.of(
                STARTING,
                "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
                "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2"
        ), positions);
    }

    @Test
    void rejectedMoveLeavesTheGameUnchanged() {
        Game game = newGame().add(move("e2e4"));
        Position before = game.position();
        assertThrows(MoveException.class, () -> game.add(move("e4e5")));
        assertEquals(before, game.position());
        assertEquals(List.of(move("e2e4")), game.moves());
        assertEquals(1, game.version());
    }

    @Test
    void failureWhileCalculatingTheNextPositionLeavesTheGameUnchanged() {
        Game game = Game.builder(id, participants, createdAt).build();
        assertThrows(RuntimeException.class, () -> game.add(move("e4e5")));
        assertEquals(List.of(), game.moves());
        assertEquals(Position.starting(), game.position());
        assertEquals(0, game.version());
    }

    @Test
    void observersReceiveThePositionBeforeEachMove() {
        List<Position> observed = new ArrayList<>();
        Game game = Game.builder(id, participants, createdAt)
                .observedBy((position, move) -> observed.add(position))
                .build();
        game.add(move("e2e4")).add(move("e7e5"));
        assertEquals(List.of(game.initialPosition(), game.initialPosition().next(move("e2e4"))), observed);
    }

    @Test
    void rebuildsAnEquivalentGameFromItsMoves() {
        Game original = newGame().add(move("e2e4")).add(move("e7e5")).add(move("g1f3"));
        Game rebuilt = builder().startingAt(original.initialPosition()).withMoves(original.moves()).build();
        assertEquals(original.position(), rebuilt.position());
        assertEquals(original.moves(), rebuilt.moves());
        assertEquals(3, rebuilt.version());
        assertEquals(id, rebuilt.id());
        assertEquals(participants, rebuilt.participants());
        assertEquals(createdAt, rebuilt.createdAt());
    }

    @Test
    void refusesToRebuildAnIllegalSequence() {
        Game.Builder builder = builder().withMoves(List.of(move("e2e4"), move("e4e5")));
        assertThrows(MoveException.class, builder::build);
    }

    @Test
    void startsFromACustomPosition() {
        Position custom = position("4k3/P7/8/8/8/8/8/4K3 w - - 0 1");
        Game game = builder().startingAt(custom).build().add(move("a7a8q"));
        assertEquals("Q3k3/8/8/8/8/8/8/4K3 b - - 0 1", fen(game.position()));
    }

    @Test
    void exposesReadOnlyHistory() {
        Game game = newGame().add(move("e2e4"));
        assertThrows(UnsupportedOperationException.class, () -> game.moves().clear());
        var iterator = game.iterator();
        iterator.next();
        assertThrows(UnsupportedOperationException.class, iterator::remove);
    }

    @Test
    void participantsHaveOneColorEach() {
        assertEquals(Optional.of(White), participants.colorOf(white));
        assertEquals(Optional.of(Black), participants.colorOf(black));
        assertEquals(Optional.empty(), participants.colorOf(new PlayerId("spectator")));
        assertThrows(IllegalArgumentException.class, () -> new Participants(white, white));
    }

    private Game newGame() {
        return builder().build();
    }

    private Game.Builder builder() {
        return Game.builder(id, participants, createdAt).observedBy(new LegalMoveObserver());
    }
}
