package software.ulpgc.chess.architecture.domain.rules;

import software.ulpgc.chess.architecture.domain.Rule;
import software.ulpgc.chess.architecture.domain.rules.piecemoves.*;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;

import java.util.List;

public class PieceMovementRule implements Rule {
    private final List<Rule> rules;

    public PieceMovementRule(Position position) {
        this.rules = List.of(
                new PawnMovementRule(position),
                new KnightMovementRule(position),
                new BishopMovementRule(position),
                new RookMovementRule(position),
                new QueenMovementRule(position),
                new KingMovementRule(position),
                new CastlingRule(position),
                new EnPassantRule(position)
        );
    }

    @Override
    public boolean isLegal(Move move) {
        return rules.stream().anyMatch(rule -> rule.isLegal(move));
    }
}
