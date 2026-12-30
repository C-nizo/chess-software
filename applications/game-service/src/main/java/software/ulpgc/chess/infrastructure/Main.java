package software.ulpgc.chess.infrastructure;

import io.javalin.Javalin;
import software.ulpgc.chess.infrastructure.adapters.out.ConsulServiceRegistrar;
import software.ulpgc.chess.infrastructure.adapters.out.HttpMatchesService;
import software.ulpgc.chess.infrastructure.adapters.out.HttpPlayersService;
import software.ulpgc.chess.infrastructure.adapters.out.JsonServiceClient;
import software.ulpgc.chess.infrastructure.adapters.out.SqliteGameStore;

import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;

public class Main {
    private static final String SERVICE_NAME = "game-service";

    static void main(String[] args) throws IOException, InterruptedException {
        int port = Integer.parseInt(args[0]);
        String nodeId = args[1];
        Path database = Path.of(args[2]);
        JsonServiceClient serviceClient = new JsonServiceClient(HttpClient.newHttpClient(), args[3]);

        Javalin app = new GameService(
                nodeId,
                SqliteGameStore.at(database),
                new HttpPlayersService(serviceClient),
                new HttpMatchesService(serviceClient),
                Clock.systemUTC()
        ).createApp().start(port);

        try {
            new ConsulServiceRegistrar(args[4]).register(nodeId, SERVICE_NAME, port);
        } catch (IOException | InterruptedException | RuntimeException e) {
            app.stop();
            throw e;
        }
    }
}
