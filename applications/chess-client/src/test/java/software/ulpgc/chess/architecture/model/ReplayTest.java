package software.ulpgc.chess.architecture.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ReplayTest {
    private static final Move ADVANCE = new Move(Square.at("e2"), Square.at("e4"), Optional.empty());
    private static final Move REPLY = new Move(Square.at("e7"), Square.at("e5"), Optional.empty());
    private final Board initial = boardWithPawnsOn("e2", "e7");
    private final Board advanced = boardWithPawnsOn("e4", "e7");
    private final Board replied = boardWithPawnsOn("e4", "e5");
    private final Replay end = Replay.atTheEndOf(new GameHistory(initial, List.of(
            new PlayedMove(ADVANCE, advanced), new PlayedMove(REPLY, replied))));

    @Test
    void startsAtTheFinalPosition() {
        assertTrue(end.isAtEnd());
        assertEquals(replied, end.board());
        assertEquals(Optional.of(REPLY), end.lastMove());
    }

    @Test
    void goesBackAndForthThroughEveryPosition() {
        Replay middle = end.previous();
        assertEquals(advanced, middle.board());
        assertEquals(Optional.of(ADVANCE), middle.lastMove());
        assertEquals(initial, middle.previous().board());
        assertEquals(Optional.empty(), middle.previous().lastMove());
        assertEquals(end, middle.previous().next().next());
    }

    @Test
    void jumpsToBothEndsAndStaysInside() {
        assertTrue(end.first().isAtStart());
        assertEquals(end, end.first().last());
        assertEquals(end, end.next());
        assertEquals(end.first(), end.first().previous());
    }

    @Test
    void jumpsToAnyStep() {
        assertEquals(advanced, end.at(1).board());
        assertEquals(Optional.of(ADVANCE), end.at(1).lastMove());
        assertEquals(end.first(), end.at(0));
    }

    @Test
    void rejectsStepsOutsideTheGame() {
        assertThrows(IllegalArgumentException.class, () -> end.at(3));
        assertThrows(IllegalArgumentException.class, () -> new Replay(end.history(), 3));
        assertThrows(IllegalArgumentException.class, () -> new Replay(end.history(), -1));
    }

    private Board boardWithPawnsOn(String white, String black) {
        return new Board(Map.of(
                Square.at(white), new Piece(Side.White, PieceType.Pawn),
                Square.at(black), new Piece(Side.Black, PieceType.Pawn)));
    }
}
