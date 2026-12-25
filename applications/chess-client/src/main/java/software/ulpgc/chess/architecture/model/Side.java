package software.ulpgc.chess.architecture.model;

public enum Side {
    White, Black;

    public Side opposite() {
        return this == White ? Black : White;
    }
}
