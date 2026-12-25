package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Piece;

public class RookMovementRule implements Rule {
    private final Position position;

    public RookMovementRule(Position position) {
        this.position = position;
    }

    @Override
    public boolean isLegal(Move move) {
        return isMovingRook(move) && move.isStraight() && isPathClear(move);
    }

    private boolean isMovingRook(Move move) {
        return position.board().holds(move.from(), Piece::isRook);
    }

    private boolean isPathClear(Move move) {
        return position.board().isPathClear(move.from(), move.to());
    }
}
