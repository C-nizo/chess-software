package software.ulpgc.chess.architecture.domain.rules.piecemoves;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;

public class EnPassantRule implements Rule {
    private final Position position;
    private final Rule pawnAttack;

    public EnPassantRule(Position position) {
        this.position = position;
        this.pawnAttack = new PawnAttackRule(position);
    }

    @Override
    public boolean isLegal(Move move) {
        return pawnAttack.isLegal(move) && isEnPassantTarget(move);
    }

    private boolean isEnPassantTarget(Move move) {
        return position.state().enPassantTarget()
                .filter(target -> target.equals(move.to()))
                .isPresent();
    }
}
