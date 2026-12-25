package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Square;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class BoardTest {
    private final Square a1 = Square.at("a1");
    private final Square a4 = Square.at("a4");

    @Test
    void pathIgnoresThePieceAtTheDestination() {
        Board board = boardWith(a1, Piece.WhiteRook).with(a4, Piece.BlackPawn);
        assertTrue(board.isPathClear(a1, a4));
    }

    @Test
    void pathIsBlockedByAnIntermediatePiece() {
        Board board = boardWith(a1, Piece.WhiteRook).with(Square.at("a3"), Piece.BlackPawn);
        assertFalse(board.isPathClear(a1, a4));
    }

    @Test
    void nextLeavesTheOriginalBoardUnchanged() {
        Board board = boardWith(a1, Piece.WhiteRook);
        Board next = board.next(a1, a4);
        assertEquals(Optional.of(Piece.WhiteRook), board.pieceAt(a1));
        assertEquals(Optional.empty(), next.pieceAt(a1));
        assertEquals(Optional.of(Piece.WhiteRook), next.pieceAt(a4));
    }

    @Test
    void isIsolatedFromTheMapUsedToCreateIt() {
        Map<Square, Piece> pieces = new HashMap<>(Map.of(a1, Piece.WhiteRook));
        Board board = new Board(pieces);
        pieces.clear();
        assertEquals(Optional.of(Piece.WhiteRook), board.pieceAt(a1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "a", "a0", "a9", "i1", "A1", "a10"})
    void rejectsUnknownSquares(String value) {
        assertThrows(IllegalArgumentException.class, () -> Square.at(value));
    }

    private Board boardWith(Square square, Piece piece) {
        return new Board(Map.of(square, piece));
    }
}
