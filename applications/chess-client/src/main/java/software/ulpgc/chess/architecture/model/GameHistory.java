package software.ulpgc.chess.architecture.model;

import java.util.List;

public record GameHistory(Board initialBoard, List<PlayedMove> played) {
    public GameHistory {
        played = List.copyOf(played);
    }

    public int size() {
        return played.size();
    }

    public List<Move> moves() {
        return played.stream().map(PlayedMove::move).toList();
    }
}
