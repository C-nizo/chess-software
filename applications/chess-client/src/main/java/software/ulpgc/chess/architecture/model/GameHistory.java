package software.ulpgc.chess.architecture.model;

import java.util.List;

public record GameHistory(Board initialBoard, List<PlayedMove> playedMoves) {
    public GameHistory {
        playedMoves = List.copyOf(playedMoves);
    }

    public int size() {
        return playedMoves.size();
    }

    public List<Move> moves() {
        return playedMoves.stream().map(PlayedMove::move).toList();
    }
}
