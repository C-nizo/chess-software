package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.ports.out.ChessService;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class HttpChessService implements ChessService {
    private static final String USERS = "/api/players/users";
    private static final String SESSIONS = "/api/players/sessions";
    private static final String ROOMS = "/api/matches/rooms";
    private static final String GAMES = "/api/games/";
    private final JsonHttpClient client;

    public HttpChessService(JsonHttpClient client) {
        this.client = client;
    }

    @Override
    public CompletableFuture<Void> register(Credentials credentials) {
        return client.sendPublic("POST", USERS, credentials, PlayerResponse.class).thenAccept(player -> {});
    }

    @Override
    public CompletableFuture<Session> openSession(Credentials credentials) {
        return client.sendPublic("POST", SESSIONS, credentials, SessionResponse.class)
                .thenApply(session -> new Session(session.token(), new PlayerId(session.playerId()), credentials.alias()));
    }

    @Override
    public CompletableFuture<Void> closeSession(Session session) {
        return client.send("DELETE", SESSIONS + "/me", session.token(), Void.class);
    }

    @Override
    public CompletableFuture<String> aliasOf(PlayerId player) {
        return client.getPublic("/api/players/" + player.value(), PlayerResponse.class).thenApply(PlayerResponse::alias);
    }

    @Override
    public CompletableFuture<Room> createRoom(Session session) {
        return room(session, "POST", ROOMS);
    }

    @Override
    public CompletableFuture<Room> joinRoom(Session session, RoomCode code) {
        return room(session, "POST", ROOMS + "/" + code.value() + "/join");
    }

    @Override
    public CompletableFuture<Room> findRoom(Session session, RoomCode code) {
        return room(session, "GET", ROOMS + "/" + code.value());
    }

    @Override
    public CompletableFuture<GameState> startGame(Session session, RoomCode code) {
        return client.send("PUT", GAMES + code.value(), session.token(), GameResponse.class).thenApply(GameResponse::toState);
    }

    @Override
    public CompletableFuture<GameState> findGame(Session session, RoomCode code) {
        return client.send("GET", GAMES + code.value(), session.token(), GameResponse.class).thenApply(GameResponse::toState);
    }

    @Override
    public CompletableFuture<List<Destination>> findDestinations(Session session, RoomCode code, Square from) {
        String path = GAMES + code.value() + "/legal-moves?from=" + from.value();
        return client.send("GET", path, session.token(), DestinationsResponse.class).thenApply(DestinationsResponse::toDestinations);
    }

    @Override
    public CompletableFuture<GameState> move(Session session, RoomCode code, Move move, int expectedVersion) {
        return client.send("POST", GAMES + code.value() + "/moves", session.token(), MoveRequest.of(move, expectedVersion), GameResponse.class)
                .thenApply(GameResponse::toState);
    }

    @Override
    public CompletableFuture<GameHistory> findHistory(Session session, RoomCode code) {
        return client.send("GET", GAMES + code.value() + "/history", session.token(), HistoryResponse.class)
                .thenApply(HistoryResponse::toHistory);
    }

    private CompletableFuture<Room> room(Session session, String method, String path) {
        return client.send(method, path, session.token(), RoomResponse.class).thenApply(RoomResponse::toRoom);
    }

    private record PlayerResponse(String alias) {
    }

    private record SessionResponse(String token, String playerId) {
    }

    private record RoomResponse(String id, String white, String black) {
        Room toRoom() {
            return new Room(new RoomCode(id), new PlayerId(white), Optional.ofNullable(black).map(PlayerId::new));
        }
    }

    private record GameResponse(String white, String black, int version, String turn, String status, String position) {
        GameState toState() {
            return new GameState(new PlayerId(white), new PlayerId(black), version,
                    turn.equals("WHITE") ? Side.White : Side.Black, statusOf(status), new FenBoardDeserializer().deserialize(position));
        }

        private static GameStatus statusOf(String status) {
            return switch (status) {
                case "CHECK" -> GameStatus.Check;
                case "CHECKMATE" -> GameStatus.Checkmate;
                case "STALEMATE" -> GameStatus.Stalemate;
                default -> GameStatus.Active;
            };
        }
    }

    private record DestinationsResponse(List<DestinationResponse> destinations) {
        List<Destination> toDestinations() {
            return destinations.stream().map(DestinationResponse::toDestination).toList();
        }
    }

    private record DestinationResponse(String to, List<Character> promotions) {
        Destination toDestination() {
            return new Destination(Square.at(to), promotions.stream().map(PieceType::of).toList());
        }
    }

    private record MoveRequest(String from, String to, String promotion, int expectedVersion) {
        static MoveRequest of(Move move, int expectedVersion) {
            String promotion = move.promotion().map(PieceType::symbol).map(String::valueOf).orElse(null);
            return new MoveRequest(move.from().value(), move.to().value(), promotion, expectedVersion);
        }
    }

    private record HistoryResponse(String initialPosition, List<HistoryEntry> moves) {
        GameHistory toHistory() {
            return new GameHistory(new FenBoardDeserializer().deserialize(initialPosition), moves.stream().map(HistoryEntry::toPlayedMove).toList());
        }
    }

    private record HistoryEntry(String move, String position) {
        PlayedMove toPlayedMove() {
            return new PlayedMove(toMove(), new FenBoardDeserializer().deserialize(position));
        }

        private Move toMove() {
            Optional<PieceType> promotion = move.length() == 4 ? Optional.empty() : Optional.of(PieceType.of(move.charAt(4)));
            return new Move(Square.at(move.substring(0, 2)), Square.at(move.substring(2, 4)), promotion);
        }
    }
}
