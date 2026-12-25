package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomId;
import software.ulpgc.chess.architecture.ports.out.RoomStore;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryRoomStore implements RoomStore {
    private final Map<RoomId, Room> rooms = new HashMap<>();

    @Override
    public synchronized void create(Room room) {
        rooms.put(room.id(), room);
    }

    @Override
    public synchronized Optional<Room> find(RoomId id) {
        return Optional.ofNullable(rooms.get(id));
    }

    @Override
    public synchronized boolean occupyBlack(RoomId id, PlayerId player) {
        if (find(id).filter(room -> !room.isReady()).isEmpty()) return false;
        rooms.computeIfPresent(id, (key, room) -> room.joinedBy(player));
        return true;
    }
}
