package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ServiceException;
import software.ulpgc.chess.architecture.model.Match;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomCode;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.ports.in.RoomInteraction;
import software.ulpgc.chess.architecture.ports.out.ChessService;

import java.util.concurrent.CompletableFuture;

public class RoomOperation implements RoomInteraction {
    private final ChessService service;

    public RoomOperation(ChessService service) {
        this.service = service;
    }

    @Override
    public CompletableFuture<Match> create(Session session) {
        return service.createRoom(session).thenApply(room -> Match.playing(session, room));
    }

    @Override
    public CompletableFuture<Match> enter(Session session, String code) {
        return find(session, code)
                .thenCompose(room -> resumeOrJoin(session, room))
                .thenApply(room -> Match.playing(session, room));
    }

    @Override
    public CompletableFuture<Match> watch(Session session, String code) {
        return find(session, code).thenApply(room -> Match.watching(session, room));
    }

    private CompletableFuture<Room> resumeOrJoin(Session session, Room room) {
        return room.sideOf(session.player()).isPresent()
                ? CompletableFuture.completedFuture(room)
                : service.joinRoom(session, room.code())
                        .exceptionallyCompose(error -> resumeIfAlreadyInside(session, room, error));
    }

    private CompletableFuture<Room> resumeIfAlreadyInside(Session session, Room room, Throwable error) {
        return ServiceException.failureOf(error) == Failure.ALREADY_IN_ROOM
                ? service.findRoom(session, room.code())
                : CompletableFuture.failedFuture(error);
    }

    private CompletableFuture<Room> find(Session session, String code) {
        try {
            return service.findRoom(session, RoomCode.typedAs(code));
        } catch (IllegalArgumentException e) {
            return CompletableFuture.failedFuture(new ServiceException(Failure.INVALID_CODE));
        }
    }
}
