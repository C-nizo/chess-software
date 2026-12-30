package software.ulpgc.chess.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.model.User;
import software.ulpgc.chess.architecture.ports.out.AccountSerializer;

public class JsonAccountSerializer implements AccountSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serializeRegistration(User user, Player player) {
        return gson.toJson(new Registration(user.id().value(), player.id().value(), player.alias().value()));
    }

    @Override
    public String serializeOpenedSession(Session session) {
        return gson.toJson(new OpenedSession(session.token().value(), session.user().value(), session.player().value()));
    }

    @Override
    public String serializeActiveSession(Session session) {
        return gson.toJson(new ActiveSession(session.user().value(), session.player().value()));
    }

    @Override
    public String serialize(Player player) {
        return gson.toJson(new PublicPlayer(player.id().value(), player.alias().value()));
    }

    private record Registration(String userId, String playerId, String alias) {
    }

    private record OpenedSession(String token, String userId, String playerId) {
    }

    private record ActiveSession(String userId, String playerId) {
    }

    private record PublicPlayer(String playerId, String alias) {
    }
}
