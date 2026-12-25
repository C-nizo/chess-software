package software.ulpgc.chess.architecture.model;

import java.util.List;

public record Destination(Square to, List<PieceType> promotions) {
    public Destination {
        promotions = List.copyOf(promotions);
    }
}
