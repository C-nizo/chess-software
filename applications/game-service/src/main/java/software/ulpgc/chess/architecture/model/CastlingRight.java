package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Square;

import java.util.Set;

public enum CastlingRight {
    WHITE_KING_SIDE('K', "e1", "h1"), WHITE_QUEEN_SIDE('Q', "e1", "a1"),
    BLACK_KING_SIDE('k', "e8", "h8"), BLACK_QUEEN_SIDE('q', "e8", "a8");

    private final char symbol;
    private final Square kingSquare;
    private final Square rookSquare;

    CastlingRight(char symbol, String kingSquare, String rookSquare) {
        this.symbol = symbol;
        this.kingSquare = Square.at(kingSquare);
        this.rookSquare = Square.at(rookSquare);
    }

    public static Set<CastlingRight> all() {
        return Set.of(values());
    }

    public static CastlingRight kingSideOf(Color color) {
        return color == Color.White ? WHITE_KING_SIDE : BLACK_KING_SIDE;
    }

    public static CastlingRight queenSideOf(Color color) {
        return color == Color.White ? WHITE_QUEEN_SIDE : BLACK_QUEEN_SIDE;
    }

    public static CastlingRight of(Color color, Move move) {
        return move.isTowardsKingSide() ? kingSideOf(color) : queenSideOf(color);
    }

    public char symbol() {
        return symbol;
    }

    public Color color() {
        return this == WHITE_KING_SIDE || this == WHITE_QUEEN_SIDE ? Color.White : Color.Black;
    }

    public Square kingSquare() {
        return kingSquare;
    }

    public Square rookSquare() {
        return rookSquare;
    }

    public boolean isLostBy(Move move) {
        return isKingOrRookSquare(move.from()) || move.to().equals(rookSquare);
    }

    private boolean isKingOrRookSquare(Square square) {
        return square.equals(kingSquare) || square.equals(rookSquare);
    }
}
