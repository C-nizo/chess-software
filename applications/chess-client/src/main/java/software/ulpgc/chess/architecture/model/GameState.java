package software.ulpgc.chess.architecture.model;

public record GameState(PlayerId white, PlayerId black, int version, Side turn, GameStatus status, Board board) {
}
