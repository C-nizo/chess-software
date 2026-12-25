package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.out.SessionStore;

public class CloseSessionOperation implements Operation {
    private final Authentication authentication;
    private final SessionStore sessions;

    public CloseSessionOperation(Authentication authentication, SessionStore sessions) {
        this.authentication = authentication;
        this.sessions = sessions;
    }

    @Override
    public Output execute(Input input) {
        sessions.close(authentication.sessionIn(input).token());
        return Output.noContent();
    }
}
