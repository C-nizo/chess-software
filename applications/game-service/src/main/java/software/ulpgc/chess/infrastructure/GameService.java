package software.ulpgc.chess.infrastructure;

import io.javalin.Javalin;
import io.javalin.config.RoutesConfig;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.domain.GameFactory;
import software.ulpgc.chess.architecture.operations.*;
import software.ulpgc.chess.architecture.ports.GameStore;
import software.ulpgc.chess.architecture.ports.MatchesService;
import software.ulpgc.chess.architecture.ports.PlayersService;
import software.ulpgc.chess.infrastructure.adapters.*;

import java.time.Clock;

public class GameService {
    private final String nodeId;
    private final GameStore store;
    private final PlayersService players;
    private final MatchesService matches;
    private final Clock clock;

    public GameService(String nodeId, GameStore store, PlayersService players, MatchesService matches, Clock clock) {
        this.nodeId = nodeId;
        this.store = store;
        this.players = players;
        this.matches = matches;
        this.clock = clock;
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
        GameFactory factory = new GameFactory();
        FenSerializer positions = new FenSerializer();
        JsonGameStateSerializer state = new JsonGameStateSerializer(positions);
        Authentication authentication = new Authentication(players);
        StoredGames games = new StoredGames(store, new JsonGameSerializer(positions),
                new JsonGameDeserializer(new FenDeserializer(), factory));

        routes.put("/games/{id}", OperationEndPoint.use(
                new CreateGameOperation(authentication, matches, games, factory, state, clock))::execute);
        routes.get("/games/{id}", OperationEndPoint.use(
                new RetrieveGameOperation(authentication, games, state))::execute);
        routes.get("/games/{id}/history", OperationEndPoint.use(
                new RetrieveGameOperation(authentication, games, new JsonGameHistorySerializer(positions)))::execute);
        routes.get("/games/{id}/legal-moves", OperationEndPoint.use(
                new FindLegalMovesOperation(authentication, games, new JsonLegalMovesSerializer()))::execute);
        routes.post("/games/{id}/moves", OperationEndPoint.use(
                new AddMoveOperation(authentication, games, state))::execute);
    }

    private void addFailures(RoutesConfig routes, FailureEndPoint failures) {
        routes.exception(OperationException.class, failures::handle);
        routes.exception(Exception.class, failures::handleUnexpected);
    }
}
