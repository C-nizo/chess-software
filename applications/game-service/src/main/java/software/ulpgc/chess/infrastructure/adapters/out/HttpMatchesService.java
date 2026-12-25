package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.ports.out.MatchesService;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public class HttpMatchesService implements MatchesService {
    private final JsonServiceClient client;

    public HttpMatchesService(JsonServiceClient client) {
        this.client = client;
    }

    @Override
    public Optional<Room> roomOf(GameId id, String token) {
        return client.get("/api/matches/rooms/" + encode(id.value()), token, 404, RoomResponse.class)
                .map(RoomResponse::toRoom);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private record RoomResponse(String white, String black) {
        Room toRoom() {
            return new Room(new PlayerId(white), Optional.ofNullable(black).map(PlayerId::new));
        }
    }
}
