package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.out.AccountSerializer;
import software.ulpgc.chess.architecture.ports.out.PlayerStore;

public class RetrievePlayerOperation implements Operation {
    private final PlayerStore players;
    private final AccountSerializer serializer;

    public RetrievePlayerOperation(PlayerStore players, AccountSerializer serializer) {
        this.players = players;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        return players.find(new PlayerId(input.require("playerId")))
                .map(serializer::serialize)
                .map(Output::ok)
                .orElseThrow(() -> new OperationException(Failure.PLAYER_NOT_FOUND));
    }
}
