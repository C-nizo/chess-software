package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface ChessService {
    CompletableFuture<Void> register(Credentials credentials);
    CompletableFuture<Session> openSession(Credentials credentials);
    CompletableFuture<Void> closeSession(Session session);
    CompletableFuture<String> aliasOf(PlayerId player);
    CompletableFuture<Room> createRoom(Session session);
    CompletableFuture<Room> joinRoom(Session session, RoomCode code);
    CompletableFuture<Room> findRoom(Session session, RoomCode code);
    CompletableFuture<GameState> startGame(Session session, RoomCode code);
    CompletableFuture<GameState> findGame(Session session, RoomCode code);
    CompletableFuture<List<Destination>> findDestinations(Session session, RoomCode code, Square from);
    CompletableFuture<GameState> move(Session session, RoomCode code, Move move, int expectedVersion);
    CompletableFuture<GameHistory> findHistory(Session session, RoomCode code);
}
