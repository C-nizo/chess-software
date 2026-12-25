package software.ulpgc.chess.infrastructure;

import io.javalin.Javalin;
import software.ulpgc.chess.infrastructure.adapters.out.ConsulServiceRegistrar;
import software.ulpgc.chess.infrastructure.adapters.out.Pbkdf2PasswordHasher;
import software.ulpgc.chess.infrastructure.adapters.out.SqliteDatabase;
import software.ulpgc.chess.infrastructure.adapters.out.SqlitePlayerStore;
import software.ulpgc.chess.infrastructure.adapters.out.SqliteSessionStore;
import software.ulpgc.chess.infrastructure.adapters.out.SqliteUserStore;

import java.io.IOException;
import java.nio.file.Path;

public class Main {
    private static final String SERVICE_NAME = "players-service";
    private static final int PASSWORD_ITERATIONS = 600_000;

    static void main(String[] args) throws IOException, InterruptedException {
        int port = Integer.parseInt(args[0]);
        String nodeId = args[1];
        SqliteDatabase database = SqliteDatabase.at(Path.of(args[2]));

        Javalin app = new PlayersService(
                nodeId,
                new SqliteUserStore(database),
                new SqlitePlayerStore(database),
                new SqliteSessionStore(database),
                new Pbkdf2PasswordHasher(PASSWORD_ITERATIONS)
        ).createApp().start(port);

        try {
            new ConsulServiceRegistrar(args[3]).register(nodeId, SERVICE_NAME, port);
        } catch (IOException | InterruptedException | RuntimeException e) {
            app.stop();
            throw e;
        }
    }
}
