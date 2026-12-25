package software.ulpgc.chess.architecture.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static software.ulpgc.chess.ChessNotation.*;

class PositionTest {

    @Test
    void updatesEveryFenFieldAlongAnOpening() {
        Position position = Position.starting();
        position = position.next(move("e2e4"));
        assertEquals("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1", fen(position));
        position = position.next(move("c7c5"));
        assertEquals("rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq c6 0 2", fen(position));
        position = position.next(move("g1f3"));
        assertEquals("rnbqkbnr/pp1ppppp/8/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2", fen(position));
        position = position.next(move("d7d6"));
        assertEquals("rnbqkbnr/pp2pppp/3p4/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 0 3", fen(position));
    }

    @ParameterizedTest
    @CsvSource({
            "e1g1, r3k2r/8/8/8/8/8/8/R4RK1 b kq - 5 9",
            "e1c1, r3k2r/8/8/8/8/8/8/2KR3R b kq - 5 9",
            "e1e2, r3k2r/8/8/8/8/8/4K3/R6R b kq - 5 9",
            "h1g1, r3k2r/8/8/8/8/8/8/R3K1R1 b Qkq - 5 9",
            "a1b1, r3k2r/8/8/8/8/8/8/1R2K2R b Kkq - 5 9",
            "h1h8, r3k2R/8/8/8/8/8/8/R3K3 b Qq - 0 9"
    })
    void updatesCastlingRights(String move, String expected) {
        Position position = position("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 4 9");
        assertEquals(expected, fen(position.next(move(move))));
    }

    @Test
    void enPassantRemovesTheCapturedPawn() {
        Position position = position("4k3/8/8/3pP3/8/8/8/4K3 w - d6 3 5");
        assertEquals("4k3/8/3P4/8/8/8/8/4K3 b - - 0 5", fen(position.next(move("e5d6"))));
    }

    @Test
    void promotionReplacesThePawnWithTheSelectedPiece() {
        Position position = position("1n2k3/P7/8/8/8/8/8/4K3 w - - 3 5");
        assertEquals("Nn2k3/8/8/8/8/8/8/4K3 b - - 0 5", fen(position.next(move("a7a8n"))));
        assertEquals("1Q2k3/8/8/8/8/8/8/4K3 b - - 0 5", fen(position.next(move("a7b8q"))));
    }
}
