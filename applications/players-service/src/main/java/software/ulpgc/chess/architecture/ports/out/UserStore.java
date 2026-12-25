package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.Alias;
import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.User;
import software.ulpgc.chess.architecture.model.UserId;

import java.util.Optional;

public interface UserStore {
    boolean register(User user, Player player);
    Optional<User> find(Alias alias);
    void deactivate(UserId id);
}
