package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.board.Square;

import java.util.Optional;

public record Move(Square from, Square to, Optional<Promotion> promotion) {

    public Move(Square from, Square to) {
        this(from, to, Optional.empty());
    }

    public Move promotingTo(Promotion promotion) {
        return new Move(from, to, Optional.of(promotion));
    }

    public int rankDifference() {
        return Math.abs(to.rankIndex() - from.rankIndex());
    }

    public int fileDifference() {
        return Math.abs(to.fileIndex() - from.fileIndex());
    }

    public int rankDirection() {
        return Integer.compare(to.rankIndex(), from.rankIndex());
    }

    public boolean isStraight() {
        return isHorizontal() || isVertical();
    }

    public boolean isDiagonal() {
        return fileDifference() == rankDifference() && fileDifference() > 0;
    }

    public boolean isVertical() {
        return fileDifference() == 0 && rankDifference() > 0;
    }

    public boolean isHorizontal() {
        return rankDifference() == 0 && fileDifference() > 0;
    }

    public boolean isSingleStep() {
        return fileDifference() <= 1 && rankDifference() <= 1;
    }

    public boolean isLShape() {
        return (fileDifference() == 2 && rankDifference() == 1) ||
                (fileDifference() == 1 && rankDifference() == 2);
    }

    public boolean isTowardsKingSide() {
        return to.fileIndex() > from.fileIndex();
    }
}
