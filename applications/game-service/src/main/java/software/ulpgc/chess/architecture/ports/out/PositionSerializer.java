package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.Position;

public interface PositionSerializer {
    String serialize(Position position);
}
