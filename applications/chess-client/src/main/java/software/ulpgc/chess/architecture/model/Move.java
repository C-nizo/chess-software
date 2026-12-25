package software.ulpgc.chess.architecture.model;

import java.util.Optional;

public record Move(Square from, Square to, Optional<PieceType> promotion) {
}
