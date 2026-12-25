package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ServiceException;
import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.ports.out.ChessService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class FakeChessService implements ChessService {
    public static final RoomCode CODE = new RoomCode("K7M2QX4B");
    private static final Piece WHITE_PAWN = new Piece(Side.White, PieceType.Pawn);
    private static final Piece BLACK_PAWN = new Piece(Side.Black, PieceType.Pawn);

    private final Map<String, String> passwords = new HashMap<>();
    private final List<PlayedMove> played = new ArrayList<>();
    private Optional<Room> room = Optional.empty();
    private Optional<GameState> game = Optional.empty();
    private Optional<Failure> failure = Optional.empty();
    private int joins = 0;
    private int gameRequests = 0;

    public static Session sessionOf(String alias) {
        return new Session("token-" + alias, new PlayerId(alias), alias);
    }

    public static GameState initialState() {
        return new GameState(new PlayerId("alice"), new PlayerId("bob"), 0, Side.White, GameStatus.Active,
                new Board(Map.of(Square.at("e2"), WHITE_PAWN, Square.at("e7"), BLACK_PAWN)));
    }

    public void failWith(Failure failure) {
        this.failure = Optional.of(failure);
    }

    public void recover() {
        this.failure = Optional.empty();
    }

    public void setRoom(String white, String black) {
        this.room = Optional.of(new Room(CODE, new PlayerId(white), Optional.of(new PlayerId(black))));
    }

    public void setGame(GameState game) {
        this.game = Optional.of(game);
    }

    public void finishWith(GameStatus status) {
        GameState last = game.orElseThrow();
        setGame(new GameState(last.white(), last.black(), last.version(), last.turn(), status, last.board()));
    }

    public int joins() {
        return joins;
    }

    public int gameRequests() {
        return gameRequests;
    }

    public List<Move> moves() {
        return played.stream().map(PlayedMove::move).toList();
    }

    @Override
    public CompletableFuture<Void> register(Credentials credentials) {
        if (passwords.containsKey(credentials.alias())) return failed(Failure.ALIAS_TAKEN);
        passwords.put(credentials.alias(), credentials.password());
        return completed(null);
    }

    @Override
    public CompletableFuture<Session> openSession(Credentials credentials) {
        return credentials.password().equals(passwords.get(credentials.alias()))
                ? completed(sessionOf(credentials.alias()))
                : failed(Failure.INVALID_CREDENTIALS);
    }

    @Override
    public CompletableFuture<Void> closeSession(Session session) {
        return completed(null);
    }

    @Override
    public CompletableFuture<String> aliasOf(PlayerId player) {
        return completed(player.value());
    }

    @Override
    public CompletableFuture<Room> createRoom(Session session) {
        room = Optional.of(new Room(CODE, session.player(), Optional.empty()));
        return completed(room.get());
    }

    @Override
    public CompletableFuture<Room> joinRoom(Session session, RoomCode code) {
        joins++;
        Room current = room.orElseThrow();
        if (current.sideOf(session.player()).isPresent()) return failed(Failure.ALREADY_IN_ROOM);
        if (current.isReady()) return failed(Failure.ROOM_FULL);
        room = Optional.of(new Room(code, current.white(), Optional.of(session.player())));
        return completed(room.get());
    }

    @Override
    public CompletableFuture<Room> findRoom(Session session, RoomCode code) {
        return found(room.filter(existing -> existing.code().equals(code)), Failure.ROOM_NOT_FOUND);
    }

    @Override
    public CompletableFuture<GameState> startGame(Session session, RoomCode code) {
        if (game.isEmpty()) game = Optional.of(initialState());
        return completed(game.get());
    }

    @Override
    public CompletableFuture<GameState> findGame(Session session, RoomCode code) {
        gameRequests++;
        return found(game, Failure.GAME_NOT_FOUND);
    }

    @Override
    public CompletableFuture<List<Destination>> findDestinations(Session session, RoomCode code, Square from) {
        return completed(List.of(new Destination(new Square(from.file(), from.rank() + 1), List.of())));
    }

    @Override
    public CompletableFuture<GameState> move(Session session, RoomCode code, Move move, int expectedVersion) {
        GameState current = game.orElseThrow();
        if (current.version() != expectedVersion) return failed(Failure.VERSION_CONFLICT);
        Map<Square, Piece> pieces = new HashMap<>(current.board().pieces());
        pieces.put(move.to(), pieces.remove(move.from()));
        game = Optional.of(new GameState(current.white(), current.black(), expectedVersion + 1,
                current.turn().opposite(), GameStatus.Active, new Board(pieces)));
        played.add(new PlayedMove(move, new Board(pieces)));
        return completed(game.get());
    }

    @Override
    public CompletableFuture<GameHistory> findHistory(Session session, RoomCode code) {
        return completed(new GameHistory(initialState().board(), played));
    }

    private <T> CompletableFuture<T> found(Optional<T> value, Failure absent) {
        return failure.isPresent() || value.isPresent() ? completed(value.orElse(null)) : failed(absent);
    }

    private <T> CompletableFuture<T> completed(T value) {
        return failure.<CompletableFuture<T>>map(this::failed).orElseGet(() -> CompletableFuture.completedFuture(value));
    }

    private <T> CompletableFuture<T> failed(Failure failure) {
        return CompletableFuture.failedFuture(new ServiceException(failure));
    }
}
