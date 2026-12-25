package software.ulpgc.chess.architecture.ports.in;

import software.ulpgc.chess.architecture.model.Credentials;
import software.ulpgc.chess.architecture.model.Session;

import java.util.concurrent.CompletableFuture;

public interface AccessInteraction {
    CompletableFuture<Session> register(Credentials credentials);
    CompletableFuture<Session> enter(Credentials credentials);
    CompletableFuture<Void> leave(Session session);
}
