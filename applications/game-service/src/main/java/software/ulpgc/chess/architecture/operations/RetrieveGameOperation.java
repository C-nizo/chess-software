package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.ports.GameSerializer;

public class RetrieveGameOperation implements Operation {
    private final Authentication authentication;
    private final StoredGames games;
    private final GameSerializer serializer;

    public RetrieveGameOperation(Authentication authentication, StoredGames games, GameSerializer serializer) {
        this.authentication = authentication;
        this.games = games;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        authentication.playerIn(input);
        return Output.ok(serializer.serialize(games.get(new GameId(input.require("id")))));
    }
}
