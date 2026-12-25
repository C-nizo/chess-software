package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.Room;

public interface RoomSerializer {
    String serialize(Room room);
}
