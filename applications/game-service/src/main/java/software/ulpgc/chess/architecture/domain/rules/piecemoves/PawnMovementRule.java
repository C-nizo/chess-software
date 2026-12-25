package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Rank;

public class PawnMovementRule implements Rule {
    private final Position position;
    private final Rule pawnAttack;

    public PawnMovementRule(Position position) {
        this.position = position;
        this.pawnAttack = new PawnAttackRule(position);
    }

    @Override
    public boolean isLegal(Move move) {
        return isAdvance(move) || isCapture(move);
    }

    private boolean isAdvance(Move move) {
        return move.isVertical() &&
                position.board().holds(move.from(), pawn -> canAdvance(pawn, move)) &&
                isDestinationEmpty(move);
    }

    private boolean canAdvance(Piece piece, Move move) {
        return piece.isPawn() &&
                piece.color().direction() == move.rankDirection() &&
                (move.rankDifference() == 1 || isDoubleAdvance(piece.color(), move));
    }

    private boolean isDoubleAdvance(Color color, Move move) {
        return move.rankDifference() == 2 &&
                move.from().rank() == startingRankOf(color) &&
                position.board().isPathClear(move.from(), move.to());
    }

    private Rank startingRankOf(Color color) {
        return color == Color.White ? Rank.Two : Rank.Seven;
    }

    private boolean isCapture(Move move) {
        return pawnAttack.isLegal(move) && !isDestinationEmpty(move);
    }

    private boolean isDestinationEmpty(Move move) {
        return position.board().pieceAt(move.to()).isEmpty();
    }
}
