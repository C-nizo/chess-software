package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.ports.out.PlayersService;

import java.util.Optional;

public class HttpPlayersService implements PlayersService {
    private final JsonServiceClient client;

    public HttpPlayersService(JsonServiceClient client) {
        this.client = client;
    }

    @Override
    public Optional<PlayerId> playerWith(String token) {
        return client.get("/api/players/sessions/me", token, 401, SessionResponse.class)
                .map(session -> new PlayerId(session.playerId()));
    }

    private record SessionResponse(String playerId) {
    }
}
