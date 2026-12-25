package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Square;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public record Position(Board board, State state) {

    public static Position starting() {
        return new Position(Board.starting(), State.starting());
    }

    public boolean canCastleKingSide() {
        return state.has(CastlingRight.kingSideOf(state.side()));
    }

    public boolean canCastleQueenSide() {
        return state.has(CastlingRight.queenSideOf(state.side()));
    }

    public boolean requiresPromotion(Move move) {
        return isPawnMove(move) && move.to().isLastRank();
    }

    public Position next(Move move) {
        return new Position(boardAfter(move), stateAfter(move));
    }

    private Board boardAfter(Move move) {
        if (isCastling(move)) return boardAfterCastling(move);
        if (isEnPassant(move)) return boardAfterEnPassant(move);
        return move.promotion()
                .map(promotion -> board.next(move.from(), move.to(), promotion.pieceOf(state.side())))
                .orElseGet(() -> board.next(move.from(), move.to()));
    }

    private Board boardAfterCastling(Move move) {
        Square rookSquare = CastlingRight.of(state.side(), move).rookSquare();
        return board.next(move.from(), move.to())
                .next(rookSquare, move.from().towards(move.to()));
    }

    private Board boardAfterEnPassant(Move move) {
        return board.next(move.from(), move.to())
                .without(Square.at(move.to().file(), move.from().rank()));
    }

    private boolean isCastling(Move move) {
        return board.holds(move.from(), Piece::isKing) && move.fileDifference() == 2;
    }

    private boolean isEnPassant(Move move) {
        return isPawnMove(move) && move.isDiagonal() && board.pieceAt(move.to()).isEmpty();
    }

    private State stateAfter(Move move) {
        return new State(
                state.side().opposite(),
                castlingRightsAfter(move),
                enPassantTargetAfter(move),
                isPawnMove(move) || isCapture(move) ? 0 : state.halfmoveClock() + 1,
                state.side() == Color.Black ? state.fullmoveNumber() + 1 : state.fullmoveNumber()
        );
    }

    private Set<CastlingRight> castlingRightsAfter(Move move) {
        return state.castlingRights().stream()
                .filter(right -> !right.isLostBy(move))
                .collect(Collectors.toSet());
    }

    private Optional<Square> enPassantTargetAfter(Move move) {
        return isPawnMove(move) && move.rankDifference() == 2
                ? Optional.of(move.from().towards(move.to()))
                : Optional.empty();
    }

    private boolean isPawnMove(Move move) {
        return board.holds(move.from(), Piece::isPawn);
    }

    private boolean isCapture(Move move) {
        return board.pieceAt(move.to()).isPresent();
    }
}
