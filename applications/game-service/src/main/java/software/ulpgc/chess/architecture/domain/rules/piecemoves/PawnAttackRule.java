package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Piece;

public class PawnAttackRule implements Rule {
    private final Position position;

    public PawnAttackRule(Position position) {
        this.position = position;
    }

    @Override
    public boolean isLegal(Move move) {
        return move.isDiagonal() &&
                move.rankDifference() == 1 &&
                position.board().holds(move.from(), piece -> isPawnFacing(piece, move));
    }

    private boolean isPawnFacing(Piece piece, Move move) {
        return piece.isPawn() && piece.color().direction() == move.rankDirection();
    }
}
