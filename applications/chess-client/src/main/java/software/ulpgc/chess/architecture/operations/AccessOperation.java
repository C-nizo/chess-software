package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.model.Credentials;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.ports.in.AccessInteraction;
import software.ulpgc.chess.architecture.ports.out.ChessService;

import java.util.concurrent.CompletableFuture;

public class AccessOperation implements AccessInteraction {
    private final ChessService service;

    public AccessOperation(ChessService service) {
        this.service = service;
    }

    @Override
    public CompletableFuture<Session> register(Credentials credentials) {
        return service.register(credentials).thenCompose(registered -> enter(credentials));
    }

    @Override
    public CompletableFuture<Session> enter(Credentials credentials) {
        return service.openSession(credentials);
    }

    @Override
    public CompletableFuture<Void> leave(Session session) {
        return service.closeSession(session);
    }
}
