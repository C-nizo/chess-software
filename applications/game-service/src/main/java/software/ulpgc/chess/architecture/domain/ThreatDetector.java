package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.domain.rules.piecemoves.*;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Square;

import java.util.List;

public class ThreatDetector {
    private final Position position;
    private final List<Rule> attackRules;

    public ThreatDetector(Position position) {
        this.position = position;
        this.attackRules = List.of(
                new PawnAttackRule(position),
                new KnightMovementRule(position),
                new BishopMovementRule(position),
                new RookMovementRule(position),
                new QueenMovementRule(position),
                new KingMovementRule(position)
        );
    }

    public boolean isInCheck(Color side) {
        return position.board().find(Piece.kingOf(side))
                .filter(square -> isSquareAttacked(square, side.opposite()))
                .isPresent();
    }

    public boolean isSquareAttacked(Square square, Color attacker) {
        return position.board().squaresOf(attacker)
                .map(from -> new Move(from, square))
                .anyMatch(this::isAttack);
    }

    private boolean isAttack(Move move) {
        return attackRules.stream().anyMatch(rule -> rule.isLegal(move));
    }
}
