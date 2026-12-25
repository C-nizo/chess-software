package software.ulpgc.chess.architecture.model;

public enum GameStatus {
    Active,
    Check,
    Checkmate,
    Stalemate;

    public boolean isFinished() {
        return this == Checkmate || this == Stalemate;
    }
}
