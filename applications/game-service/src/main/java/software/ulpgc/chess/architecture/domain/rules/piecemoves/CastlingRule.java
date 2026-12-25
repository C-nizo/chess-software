package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.domain.ThreatDetector;
import software.ulpgc.chess.architecture.model.CastlingRight;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;

public class CastlingRule implements Rule {
    private final Position position;
    private final ThreatDetector threats;

    public CastlingRule(Position position) {
        this.position = position;
        this.threats = new ThreatDetector(position);
    }

    @Override
    public boolean isLegal(Move move) {
        return isCastlingMove(move)
                && hasCastlingRight(move)
                && isPathClear(move)
                && !threats.isInCheck(side())
                && !passesThroughAttackedSquare(move);
    }

    private boolean isCastlingMove(Move move) {
        return position.board().holds(move.from(), Piece::isKing)
                && move.isHorizontal()
                && move.fileDifference() == 2;
    }

    private boolean hasCastlingRight(Move move) {
        return move.isTowardsKingSide()
                ? position.canCastleKingSide()
                : position.canCastleQueenSide();
    }

    private boolean isPathClear(Move move) {
        return position.board().isPathClear(move.from(), CastlingRight.of(side(), move).rookSquare());
    }

    private boolean passesThroughAttackedSquare(Move move) {
        return threats.isSquareAttacked(move.from().towards(move.to()), side().opposite());
    }

    private Color side() {
        return position.state().side();
    }
}
