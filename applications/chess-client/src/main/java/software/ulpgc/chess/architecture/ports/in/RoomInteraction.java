package software.ulpgc.chess.architecture.ports.in;

import software.ulpgc.chess.architecture.model.Match;
import software.ulpgc.chess.architecture.model.Session;

import java.util.concurrent.CompletableFuture;

public interface RoomInteraction {
    CompletableFuture<Match> create(Session session);
    CompletableFuture<Match> enter(Session session, String code);
    CompletableFuture<Match> watch(Session session, String code);
}
