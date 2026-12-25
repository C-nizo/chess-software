package software.ulpgc.chess.architecture.model;

import java.util.Map;
import java.util.Optional;

public record Board(Map<Square, Piece> pieces) {
    public Board {
        pieces = Map.copyOf(pieces);
    }

    public Optional<Piece> pieceAt(Square square) {
        return Optional.ofNullable(pieces.get(square));
    }

    public Optional<Square> kingOf(Side side) {
        return pieces.entrySet().stream()
                .filter(entry -> entry.getValue().equals(new Piece(side, PieceType.King)))
                .map(Map.Entry::getKey)
                .findFirst();
    }
}
