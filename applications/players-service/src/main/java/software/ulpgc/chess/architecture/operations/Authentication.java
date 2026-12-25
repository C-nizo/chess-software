package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.model.SessionToken;
import software.ulpgc.chess.architecture.ports.in.Operation.Input;
import software.ulpgc.chess.architecture.ports.out.SessionStore;

public class Authentication {
    private final SessionStore sessions;

    public Authentication(SessionStore sessions) {
        this.sessions = sessions;
    }

    public Session sessionIn(Input input) {
        return input.get("token")
                .map(SessionToken::new)
                .flatMap(sessions::findActive)
                .orElseThrow(() -> new OperationException(Failure.INVALID_SESSION));
    }
}
