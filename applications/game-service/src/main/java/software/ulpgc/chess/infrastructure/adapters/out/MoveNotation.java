package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Promotion;
import software.ulpgc.chess.architecture.model.board.Square;

class MoveNotation {
    String format(Move move) {
        return move.from().value() + move.to().value() + promotionOf(move);
    }

    Move parse(String value) {
        Move move = new Move(Square.at(value.substring(0, 2)), Square.at(value.substring(2, 4)));
        return value.length() == 4 ? move : move.promotingTo(Promotion.of(value.substring(4)));
    }

    private String promotionOf(Move move) {
        return move.promotion().map(Promotion::symbol).map(String::valueOf).orElse("");
    }
}
