package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.model.User;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.out.AccountSerializer;
import software.ulpgc.chess.architecture.ports.out.PasswordHasher;
import software.ulpgc.chess.architecture.ports.out.SessionStore;
import software.ulpgc.chess.architecture.ports.out.UserStore;

public class OpenSessionOperation implements Operation {
    private final UserStore users;
    private final SessionStore sessions;
    private final PasswordHasher hasher;
    private final AccountSerializer serializer;

    public OpenSessionOperation(UserStore users, SessionStore sessions, PasswordHasher hasher, AccountSerializer serializer) {
        this.users = users;
        this.sessions = sessions;
        this.hasher = hasher;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Session session = Session.openedBy(userWith(Credentials.from(input, Failure.INVALID_CREDENTIALS)));
        sessions.open(session);
        return Output.created(serializer.serializeOpenedSession(session));
    }

    private User userWith(Credentials credentials) {
        return users.find(credentials.alias())
                .filter(User::isActive)
                .filter(user -> hasher.matches(credentials.password(), user.passwordHash()))
                .orElseThrow(() -> new OperationException(Failure.INVALID_CREDENTIALS));
    }
}
