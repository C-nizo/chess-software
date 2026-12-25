package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Piece;

public class KingMovementRule implements Rule {
    private final Position position;

    public KingMovementRule(Position position) {
        this.position = position;
    }

    @Override
    public boolean isLegal(Move move) {
        return isMovingKing(move) && move.isSingleStep();
    }

    private boolean isMovingKing(Move move) {
        return position.board().holds(move.from(), Piece::isKing);
    }
}
