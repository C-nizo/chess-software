package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.GameId;

import java.util.Optional;

public interface GameStore {
    Optional<String> load(GameId id);
    boolean save(GameId id, String serializedGame, int version);
}
