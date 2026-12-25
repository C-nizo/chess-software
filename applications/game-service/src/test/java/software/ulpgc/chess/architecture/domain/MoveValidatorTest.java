package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.model.MoveException;
import software.ulpgc.chess.architecture.model.board.Square;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.ChessNotation.*;

class MoveValidatorTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            knight          | 4k3/8/8/8/3N4/8/8/4K3 w - - 0 1     | d4 | b3 b5 c2 c6 e2 e6 f3 f5
            bishop          | 4k3/8/1p6/8/3B4/8/1P6/4K3 w - - 0 1 | d4 | b6 c3 c5 e3 e5 f2 f6 g1 g7 h8
            rook            | 4k3/8/3p4/8/1P1R4/8/8/4K3 w - - 0 1 | d4 | c4 d1 d2 d3 d5 d6 e4 f4 g4 h4
            queen           | 4k3/8/8/8/8/8/PP6/QN2K3 w - - 0 1   | a1 |
            king            | 4k3/8/8/8/8/8/3P4/4K3 w - - 0 1     | e1 | d1 e2 f1 f2
            white pawn      | 4k3/8/8/8/8/3p1p2/4P3/4K3 w - - 0 1 | e2 | d3 e3 e4 f3
            black pawn      | 4k3/4p3/3P1P2/8/8/8/8/4K3 b - - 0 1 | e7 | d6 e5 e6 f6
            moved pawn      | 4k3/8/8/8/8/4P3/8/4K3 w - - 0 1     | e3 | e4
            blocked pawn    | 4k3/8/8/8/8/4p3/4P3/4K3 w - - 0 1   | e2 |
            half blocked    | 4k3/8/8/8/4p3/8/4P3/4K3 w - - 0 1   | e2 | e3
            pinned rook     | 4r1k1/8/8/8/8/8/4R3/4K3 w - - 0 1   | e2 | e3 e4 e5 e6 e7 e8
            pinned knight   | 4r1k1/8/8/8/8/8/4N3/4K3 w - - 0 1   | e2 |
            answering check | 4r1k1/8/8/8/8/8/3R4/4K3 w - - 0 1   | d2 | e2
            """)
    void findsTheDestinationsOfEachPiece(String piece, String fen, String from, String expected) {
        Set<String> destinations = new LegalMoves(position(fen)).from(Square.at(from)).stream()
                .map(move -> move.to().value())
                .collect(Collectors.toSet());
        assertEquals(expected == null ? Set.of() : Set.of(expected.split(" ")), destinations);
    }

    @ParameterizedTest
    @ValueSource(strings = {"e7e5", "e4e5", "e2e2", "e2e5", "a1a2", "e2d3", "e2e4q"})
    void rejectsIllegalOpeningMoves(String move) {
        assertFalse(new MoveValidator(position(STARTING)).isLegal(move(move)));
    }

    @Test
    void neverCapturesTheKing() {
        assertFalse(isLegal("4k3/4R3/8/8/8/8/8/4K3 w - - 0 1", "e7e8"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            both sides free         | r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1    | true  | true
            black castles           | r3k2r/8/8/8/8/8/8/R3K2R b KQkq - 0 1    | true  | true
            no rights               | r3k2r/8/8/8/8/8/8/R3K2R w kq - 0 1      | false | false
            in check                | 4k3/8/8/8/4r3/8/8/R3K2R w KQ - 0 1      | false | false
            crossed square attacked | 4k3/8/8/8/5r2/8/8/R3K2R w KQ - 0 1      | false | true
            final square attacked   | 4k3/8/8/8/6r1/8/8/R3K2R w KQ - 0 1      | false | true
            only rook path attacked | 4k3/8/8/8/1r6/8/8/R3K2R w KQ - 0 1      | true  | true
            path occupied           | 4k3/8/8/8/8/8/8/RN2K1NR w KQ - 0 1      | false | false
            """)
    void appliesCastlingConditions(String name, String fen, boolean kingSide, boolean queenSide) {
        String rank = fen.contains(" w ") ? "1" : "8";
        assertEquals(kingSide, isLegal(fen, "e" + rank + "g" + rank));
        assertEquals(queenSide, isLegal(fen, "e" + rank + "c" + rank));
    }

    @Test
    void enPassantIsOnlyAvailableOnTheNextMove() {
        assertTrue(isLegal("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 5", "e5d6"));
        assertFalse(isLegal("4k3/8/8/3pP3/8/8/8/4K3 w - - 0 5", "e5d6"));
    }

    @Test
    void enPassantCannotExposeTheKing() {
        assertFalse(isLegal("4k3/8/8/K2pP2r/8/8/8/8 w - d6 0 5", "e5d6"));
    }

    @Test
    void promotionRequiresASelectedPiece() {
        String fen = "4k3/P7/8/8/8/8/8/4K3 w - - 0 1";
        assertFalse(isLegal(fen, "a7a8"));
        assertEquals(
                Set.of(move("a7a8q"), move("a7a8r"), move("a7a8b"), move("a7a8n")),
                Set.copyOf(new LegalMoves(position(fen)).from(Square.at("a7")))
        );
    }

    @Test
    void acceptsACustomListOfRules() {
        MoveValidator validator = new MoveValidator(List.of(move -> move.isVertical()));
        assertTrue(validator.isLegal(move("a1a5")));
        assertThrows(MoveException.class, () -> validator.check(move("a1b1")));
    }

    private boolean isLegal(String fen, String move) {
        return new MoveValidator(position(fen)).isLegal(move(move));
    }
}
