package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.PlayerId;

import java.util.Optional;

public interface PlayerStore {
    Optional<Player> find(PlayerId id);
}
