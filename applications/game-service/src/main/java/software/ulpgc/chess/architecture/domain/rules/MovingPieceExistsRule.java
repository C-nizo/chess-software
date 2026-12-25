package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;

public class MovingPieceExistsRule implements Rule {
    private final Position position;

    public MovingPieceExistsRule(Position position) {
        this.position = position;
    }

    @Override
    public boolean isLegal(Move move) {
        return position.board().holds(move.from(), piece -> piece.color() == position.state().side());
    }
}
