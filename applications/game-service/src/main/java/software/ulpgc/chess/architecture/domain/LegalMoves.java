package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.Promotion;
import software.ulpgc.chess.architecture.model.board.Square;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public class LegalMoves {
    private final Position position;
    private final MoveValidator validator;

    public LegalMoves(Position position) {
        this.position = position;
        this.validator = new MoveValidator(position);
    }

    public List<Move> from(Square square) {
        return legalMovesFrom(square).toList();
    }

    public List<Move> all() {
        return allLegalMoves().toList();
    }

    public boolean isEmpty() {
        return allLegalMoves().findAny().isEmpty();
    }

    private Stream<Move> allLegalMoves() {
        return position.board().squaresOf(position.state().side()).flatMap(this::legalMovesFrom);
    }

    private Stream<Move> legalMovesFrom(Square from) {
        return Square.all()
                .map(to -> new Move(from, to))
                .flatMap(this::withPromotions)
                .filter(validator::isLegal);
    }

    private Stream<Move> withPromotions(Move move) {
        return position.requiresPromotion(move)
                ? Arrays.stream(Promotion.values()).map(move::promotingTo)
                : Stream.of(move);
    }
}
