package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.ports.GameDeserializer;
import software.ulpgc.chess.architecture.ports.GameSerializer;
import software.ulpgc.chess.architecture.ports.GameStore;

import java.util.Optional;

public class StoredGames {
    private final GameStore store;
    private final GameSerializer serializer;
    private final GameDeserializer deserializer;

    public StoredGames(GameStore store, GameSerializer serializer, GameDeserializer deserializer) {
        this.store = store;
        this.serializer = serializer;
        this.deserializer = deserializer;
    }

    public Optional<Game> find(GameId id) {
        return store.load(id).map(deserializer::deserialize);
    }

    public Game get(GameId id) {
        return find(id).orElseThrow(() -> new OperationException(Failure.GAME_NOT_FOUND));
    }

    public boolean save(Game game) {
        return store.save(game.id(), serializer.serialize(game), game.version());
    }
}
