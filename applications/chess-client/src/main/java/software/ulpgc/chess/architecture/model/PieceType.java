package software.ulpgc.chess.architecture.model;

import java.util.Arrays;

public enum PieceType {
    King('k'), Queen('q'), Rook('r'), Bishop('b'), Knight('n'), Pawn('p');

    private final char symbol;

    PieceType(char symbol) {
        this.symbol = symbol;
    }

    public char symbol() {
        return symbol;
    }

    public static PieceType of(char symbol) {
        return Arrays.stream(values())
                .filter(type -> type.symbol == symbol)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown piece: " + symbol));
    }
}
