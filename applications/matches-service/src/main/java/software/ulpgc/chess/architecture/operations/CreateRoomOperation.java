package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.out.RoomSerializer;
import software.ulpgc.chess.architecture.ports.out.RoomStore;

public class CreateRoomOperation implements Operation {
    private final Authentication authentication;
    private final RoomStore rooms;
    private final RoomSerializer serializer;

    public CreateRoomOperation(Authentication authentication, RoomStore rooms, RoomSerializer serializer) {
        this.authentication = authentication;
        this.rooms = rooms;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Room room = Room.createdBy(authentication.playerIn(input));
        rooms.create(room);
        return Output.created(serializer.serialize(room));
    }
}
