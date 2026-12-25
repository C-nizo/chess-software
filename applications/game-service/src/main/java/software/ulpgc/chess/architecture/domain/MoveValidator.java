package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.domain.rules.*;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.MoveException;
import software.ulpgc.chess.architecture.model.Position;

import java.util.List;

public class MoveValidator {
    private final List<Rule> rules;

    public MoveValidator(Position position) {
        this(List.of(
                new DifferentSquareRule(),
                new MovingPieceExistsRule(position),
                new OpponentCaptureRule(position),
                new PieceMovementRule(position),
                new PromotionRule(position),
                new KingSafetyRule(position)
        ));
    }

    public MoveValidator(List<Rule> rules) {
        this.rules = List.copyOf(rules);
    }

    public boolean isLegal(Move move) {
        return rules.stream().allMatch(rule -> rule.isLegal(move));
    }

    public void check(Move move) throws MoveException {
        if (isLegal(move)) return;
        throw new MoveException("Illegal move from " + move.from().value() + " to " + move.to().value());
    }
}
