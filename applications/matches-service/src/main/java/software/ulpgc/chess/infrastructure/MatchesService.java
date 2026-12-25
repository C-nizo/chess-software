package software.ulpgc.chess.infrastructure;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.operations.Authentication;
import software.ulpgc.chess.architecture.operations.CreateRoomOperation;
import software.ulpgc.chess.architecture.operations.JoinRoomOperation;
import software.ulpgc.chess.architecture.operations.RetrieveRoomOperation;
import software.ulpgc.chess.architecture.ports.out.PlayersService;
import software.ulpgc.chess.architecture.ports.out.RoomStore;
import software.ulpgc.chess.infrastructure.adapters.in.FailureEndPoint;
import software.ulpgc.chess.infrastructure.adapters.in.OperationEndPoint;
import software.ulpgc.chess.infrastructure.adapters.out.JsonRoomSerializer;

public class MatchesService {
    private final String nodeId;
    private final RoomStore rooms;
    private final PlayersService players;

    public MatchesService(String nodeId, RoomStore rooms, PlayersService players) {
        this.nodeId = nodeId;
        this.rooms = rooms;
        this.players = players;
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
        JsonRoomSerializer serializer = new JsonRoomSerializer();
        Authentication authentication = new Authentication(players);

        routes.post("/matches/rooms", OperationEndPoint.use(
                new CreateRoomOperation(authentication, rooms, serializer))::execute);
        routes.get("/matches/rooms/{roomId}", OperationEndPoint.use(
                new RetrieveRoomOperation(authentication, rooms, serializer))::execute);
        routes.post("/matches/rooms/{roomId}/join", OperationEndPoint.use(
                new JoinRoomOperation(authentication, rooms, serializer))::execute);
    }

    private void addFailures(RoutesConfig routes, FailureEndPoint failures) {
        routes.exception(OperationException.class, failures::handle);
        routes.exception(Exception.class, failures::handleUnexpected);
    }
}
