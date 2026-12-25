package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.model.SessionToken;

import java.util.Optional;

public interface SessionStore {
    void open(Session session);
    Optional<Session> findActive(SessionToken token);
    void close(SessionToken token);
}
