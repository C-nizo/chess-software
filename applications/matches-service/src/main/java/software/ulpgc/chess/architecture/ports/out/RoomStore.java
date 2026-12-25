package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomId;

import java.util.Optional;

public interface RoomStore {
    void create(Room room);
    Optional<Room> find(RoomId id);
    boolean occupyBlack(RoomId id, PlayerId player);
}
