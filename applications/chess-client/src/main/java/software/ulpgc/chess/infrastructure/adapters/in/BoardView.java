package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.Destination;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Side;
import software.ulpgc.chess.architecture.model.Square;

import java.util.List;
import java.util.Map;
import java.util.Optional;

record BoardView(Board board, Side bottomSide, Optional<Square> selectedSquare, List<Destination> destinations,
                 Optional<Move> lastMove, Optional<Square> checkedKing) {

    static BoardView empty(Side bottomSide) {
        return new BoardView(new Board(Map.of()), bottomSide, Optional.empty(), List.of(), Optional.empty(), Optional.empty());
    }

    boolean isDestination(Square square) {
        return destinations.stream().anyMatch(destination -> destination.to().equals(square));
    }

    boolean isLastMove(Square square) {
        return lastMove.filter(move -> move.from().equals(square) || move.to().equals(square)).isPresent();
    }
}
