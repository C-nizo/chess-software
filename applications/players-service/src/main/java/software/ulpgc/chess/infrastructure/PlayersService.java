package software.ulpgc.chess.infrastructure;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.operations.*;
import software.ulpgc.chess.architecture.ports.out.PasswordHasher;
import software.ulpgc.chess.architecture.ports.out.PlayerStore;
import software.ulpgc.chess.architecture.ports.out.SessionStore;
import software.ulpgc.chess.architecture.ports.out.UserStore;
import software.ulpgc.chess.infrastructure.adapters.in.FailureEndPoint;
import software.ulpgc.chess.infrastructure.adapters.in.OperationEndPoint;
import software.ulpgc.chess.infrastructure.adapters.out.JsonAccountSerializer;

public class PlayersService {
    private final String nodeId;
    private final UserStore users;
    private final PlayerStore players;
    private final SessionStore sessions;
    private final PasswordHasher hasher;

    public PlayersService(String nodeId, UserStore users, PlayerStore players, SessionStore sessions, PasswordHasher hasher) {
        this.nodeId = nodeId;
        this.users = users;
        this.players = players;
        this.sessions = sessions;
        this.hasher = hasher;
    }

    public Javalin createApp() {
        return Javalin.create(config -> {
            config.routes.before(context -> context.header("X-Node", nodeId));
            config.routes.get("/health", context -> context.result("OK"));
            addOperations(config.routes);
            addFailures(config.routes, new FailureEndPoint());
        });
    }

    private void addOperations(RoutesConfig routes) {
        JsonAccountSerializer serializer = new JsonAccountSerializer();
        Authentication authentication = new Authentication(sessions);

        routes.post("/players/users", OperationEndPoint.use(
                new RegisterUserOperation(users, hasher, serializer))::execute);
        routes.delete("/players/users/me", OperationEndPoint.use(
                new DeactivateUserOperation(authentication, users))::execute);
        routes.post("/players/sessions", OperationEndPoint.use(
                new OpenSessionOperation(users, sessions, hasher, serializer))::execute);
        routes.get("/players/sessions/me", OperationEndPoint.use(
                new RetrieveSessionOperation(authentication, serializer))::execute);
        routes.delete("/players/sessions/me", OperationEndPoint.use(
                new CloseSessionOperation(authentication, sessions))::execute);
        routes.get("/players/{playerId}", OperationEndPoint.use(
                new RetrievePlayerOperation(players, serializer))::execute);
    }

    private void addFailures(RoutesConfig routes, FailureEndPoint failures) {
        routes.exception(OperationException.class, failures::handle);
        routes.exception(Exception.class, failures::handleUnexpected);
    }
}
