package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.model.PlayerId;

import java.util.Optional;

public interface PlayersService {
    Optional<PlayerId> playerWith(String token);
}
