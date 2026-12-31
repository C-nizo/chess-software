package software.ulpgc.chess.architecture.model;

public record Square(int file, int rank) {
    public static final int BOARD_SIZE = 8;

    public Square {
        if (file < 0 || file >= BOARD_SIZE || rank < 0 || rank >= BOARD_SIZE)
            throw new IllegalArgumentException("Square outside the board");
    }

    public static Square at(String name) {
        return new Square(name.charAt(0) - 'a', name.charAt(1) - '1');
    }

    public String value() {
        return "" + (char) ('a' + file) + (char) ('1' + rank);
    }
}
