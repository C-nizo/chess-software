package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.model.User;

public interface AccountSerializer {
    String serializeRegistration(User user, Player player);
    String serializeOpened(Session session);
    String serializeActive(Session session);
    String serialize(Player player);
}
