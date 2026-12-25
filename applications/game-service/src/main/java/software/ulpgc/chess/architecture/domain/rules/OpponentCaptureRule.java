package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Piece;

public class OpponentCaptureRule implements Rule {
    private final Position position;

    public OpponentCaptureRule(Position position) {
        this.position = position;
    }

    @Override
    public boolean isLegal(Move move) {
        return position.board().pieceAt(move.to())
                .map(this::isCapturable)
                .orElse(true);
    }

    private boolean isCapturable(Piece piece) {
        return piece.color() != position.state().side() && !piece.isKing();
    }
}
