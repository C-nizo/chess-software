package software.ulpgc.chess.infrastructure;

import software.ulpgc.chess.infrastructure.adapters.out.HttpPlayersService;
import software.ulpgc.chess.infrastructure.adapters.out.JsonServiceClient;
import software.ulpgc.chess.infrastructure.adapters.out.SqliteRoomStore;

import java.net.http.HttpClient;
import java.nio.file.Path;

public class Main {

    static void main(String[] args) {
        int port = Integer.parseInt(args[0]);
        String nodeId = args[1];
        Path database = Path.of(args[2]);
        JsonServiceClient gateway = new JsonServiceClient(HttpClient.newHttpClient(), args[3]);

        new MatchesService(nodeId, SqliteRoomStore.at(database), new HttpPlayersService(gateway))
                .createApp()
                .start(port);
    }
}
