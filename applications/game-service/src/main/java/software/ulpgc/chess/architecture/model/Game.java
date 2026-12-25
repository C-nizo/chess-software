package software.ulpgc.chess.architecture.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Game implements Iterable<Position> {
    private final GameId id;
    private final Participants participants;
    private final Instant createdAt;
    private final List<Move> moves = new ArrayList<>();
    private final List<Position> positions = new ArrayList<>();
    private final List<Observer> observers = new ArrayList<>();

    private Game(Builder builder) {
        this.id = builder.id;
        this.participants = builder.participants;
        this.createdAt = builder.createdAt;
        this.positions.add(builder.initialPosition);
    }

    public static Builder builder(GameId id, Participants participants, Instant createdAt) {
        return new Builder(id, participants, createdAt);
    }

    public Game add(Move move) throws MoveException {
        Position current = position();
        observers.forEach(observer -> observer.check(current, move));
        Position next = current.next(move);
        moves.add(move);
        positions.add(next);
        return this;
    }

    public Game add(Observer observer) {
        observers.add(observer);
        return this;
    }

    public GameId id() {
        return id;
    }

    public Participants participants() {
        return participants;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public List<Move> moves() {
        return List.copyOf(moves);
    }

    public Position position() {
        return positions.getLast();
    }

    public Position initialPosition() {
        return positions.getFirst();
    }

    public int version() {
        return moves.size();
    }

    @Override
    public Iterator<Position> iterator() {
        return List.copyOf(positions).iterator();
    }

    public static class Builder {
        private final GameId id;
        private final Participants participants;
        private final Instant createdAt;
        private final List<Observer> observers = new ArrayList<>();
        private Position initialPosition = Position.starting();
        private List<Move> moves = List.of();

        private Builder(GameId id, Participants participants, Instant createdAt) {
            this.id = id;
            this.participants = participants;
            this.createdAt = createdAt;
        }

        public Builder startingAt(Position position) {
            this.initialPosition = position;
            return this;
        }

        public Builder observedBy(Observer observer) {
            this.observers.add(observer);
            return this;
        }

        public Builder withMoves(List<Move> moves) {
            this.moves = List.copyOf(moves);
            return this;
        }

        public Game build() {
            Game game = new Game(this);
            observers.forEach(game::add);
            moves.forEach(game::add);
            return game;
        }
    }
}
