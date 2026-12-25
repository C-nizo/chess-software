package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Piece;

public class BishopMovementRule implements Rule {
    private final Position position;

    public BishopMovementRule(Position position) {
        this.position = position;
    }

    @Override
    public boolean isLegal(Move move) {
        return isMovingBishop(move) && move.isDiagonal() && isPathClear(move);
    }

    private boolean isMovingBishop(Move move) {
        return position.board().holds(move.from(), Piece::isBishop);
    }

    private boolean isPathClear(Move move) {
        return position.board().isPathClear(move.from(), move.to());
    }
}
