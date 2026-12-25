package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.model.Room;

import java.util.Optional;

public interface MatchesService {
    Optional<Room> roomOf(GameId id, String token);
}
