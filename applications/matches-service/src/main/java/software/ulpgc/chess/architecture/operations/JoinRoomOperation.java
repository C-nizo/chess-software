package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomId;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.out.RoomSerializer;
import software.ulpgc.chess.architecture.ports.out.RoomStore;

public class JoinRoomOperation implements Operation {
    private final Authentication authentication;
    private final RoomStore rooms;
    private final RoomSerializer serializer;

    public JoinRoomOperation(Authentication authentication, RoomStore rooms, RoomSerializer serializer) {
        this.authentication = authentication;
        this.rooms = rooms;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        PlayerId player = authentication.playerIn(input);
        Room room = rooms.find(new RoomId(input.require("roomId")))
                .orElseThrow(() -> new OperationException(Failure.ROOM_NOT_FOUND));
        if (room.has(player)) throw new OperationException(Failure.ALREADY_IN_ROOM);
        if (!rooms.occupyBlack(room.id(), player)) throw new OperationException(Failure.ROOM_FULL);
        return Output.ok(serializer.serialize(room.joinedBy(player)));
    }
}
