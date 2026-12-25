package software.ulpgc.chess.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.ports.out.RoomSerializer;

public class JsonRoomSerializer implements RoomSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(Room room) {
        return gson.toJson(new RoomView(
                room.id().value(),
                room.isReady() ? "READY" : "WAITING",
                room.white().value(),
                room.black().map(PlayerId::value).orElse(null)
        ));
    }

    private record RoomView(String id, String status, String white, String black) {
    }
}
