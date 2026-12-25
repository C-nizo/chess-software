package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.RoomId;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.out.RoomSerializer;
import software.ulpgc.chess.architecture.ports.out.RoomStore;

public class RetrieveRoomOperation implements Operation {
    private final Authentication authentication;
    private final RoomStore rooms;
    private final RoomSerializer serializer;

    public RetrieveRoomOperation(Authentication authentication, RoomStore rooms, RoomSerializer serializer) {
        this.authentication = authentication;
        this.rooms = rooms;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        authentication.playerIn(input);
        return rooms.find(new RoomId(input.require("roomId")))
                .map(serializer::serialize)
                .map(Output::ok)
                .orElseThrow(() -> new OperationException(Failure.ROOM_NOT_FOUND));
    }
}
