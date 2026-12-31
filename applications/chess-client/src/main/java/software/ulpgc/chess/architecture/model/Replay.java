package software.ulpgc.chess.architecture.model;

import java.util.Optional;

public record Replay(GameHistory history, int step) {
    public Replay {
        if (step < 0 || step > history.size()) throw new IllegalArgumentException("Step outside the game");
    }

    public static Replay atTheEndOf(GameHistory history) {
        return new Replay(history, history.size());
    }

    public Replay first() {
        return new Replay(history, 0);
    }

    public Replay previous() {
        return isAtStart() ? this : new Replay(history, step - 1);
    }

    public Replay next() {
        return isAtEnd() ? this : new Replay(history, step + 1);
    }

    public Replay last() {
        return atTheEndOf(history);
    }

    public Replay at(int step) {
        return new Replay(history, step);
    }

    public boolean isAtStart() {
        return step == 0;
    }

    public boolean isAtEnd() {
        return step == history.size();
    }

    public Board board() {
        return isAtStart() ? history.initialBoard() : current().board();
    }

    public Optional<Move> lastMove() {
        return isAtStart() ? Optional.empty() : Optional.of(current().move());
    }

    private PlayedMove current() {
        return history.playedMoves().get(step - 1);
    }
}
