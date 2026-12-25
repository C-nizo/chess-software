package software.ulpgc.chess.architecture.model.board;

public enum Color {
    White(1),
    Black(-1);

    private final int direction;

    Color(int direction) {
        this.direction = direction;
    }

    public int direction() {
        return direction;
    }

    public Color opposite() {
        return this == White ? Black : White;
    }
}
