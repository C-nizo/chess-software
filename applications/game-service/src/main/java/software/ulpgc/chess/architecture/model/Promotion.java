package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;

import java.util.Arrays;

public enum Promotion {
    Queen('q'), Rook('r'), Bishop('b'), Knight('n');

    private final char symbol;

    Promotion(char symbol) {
        this.symbol = symbol;
    }

    public char symbol() {
        return symbol;
    }

    public static Promotion of(String value) {
        if (value.length() != 1) throw new IllegalArgumentException("Unknown promotion: " + value);
        return of(value.charAt(0));
    }

    public static Promotion of(char symbol) {
        return Arrays.stream(values())
                .filter(promotion -> promotion.symbol == symbol)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown promotion: " + symbol));
    }

    public Piece pieceOf(Color color) {
        return Piece.of(color, symbol);
    }
}
