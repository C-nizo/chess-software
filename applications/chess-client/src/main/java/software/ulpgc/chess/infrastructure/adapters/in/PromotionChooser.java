package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.PieceType;

import java.util.List;
import java.util.Optional;

interface PromotionChooser {
    Optional<PieceType> choose(List<PieceType> options);
}
