package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Square;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

class FenBoardDeserializer {
    private static final Pattern EMPTY_SQUARES = Pattern.compile("[1-8]");

    Board deserialize(String value) {
        Board board = new Board(piecesIn(value.split("/", -1)));
        check(hasOneKing(board, Color.White) && hasOneKing(board, Color.Black), "each side needs one king");
        check(hasNoPawnOnLastRank(board), "pawns cannot stand on the last rank");
        return board;
    }

    private Map<Square, Piece> piecesIn(String[] ranks) {
        check(ranks.length == 8, "the board needs eight ranks");
        Map<Square, Piece> pieces = new HashMap<>();
        for (int i = 0; i < ranks.length; i++)
            pieces.putAll(piecesIn(expand(ranks[i]), 7 - i));
        return pieces;
    }

    private String expand(String rank) {
        return EMPTY_SQUARES.matcher(rank).replaceAll(this::emptySquares);
    }

    private String emptySquares(MatchResult match) {
        return " ".repeat(Integer.parseInt(match.group()));
    }

    private Map<Square, Piece> piecesIn(String symbols, int rank) {
        check(symbols.length() == 8, "each rank needs eight squares");
        Map<Square, Piece> pieces = new HashMap<>();
        for (int file = 0; file < symbols.length(); file++)
            if (symbols.charAt(file) != ' ')
                pieces.put(Square.at(file, rank), Piece.of(symbols.charAt(file)));
        return pieces;
    }

    private boolean hasOneKing(Board board, Color color) {
        return board.pieces().values().stream()
                .filter(piece -> piece == Piece.kingOf(color))
                .count() == 1;
    }

    private boolean hasNoPawnOnLastRank(Board board) {
        return Arrays.stream(Color.values())
                .flatMap(board::squaresOf)
                .filter(Square::isLastRank)
                .noneMatch(square -> board.holds(square, Piece::isPawn));
    }

    private void check(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException("Invalid FEN: " + message);
    }
}
