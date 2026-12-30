package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.ports.out.GameDeserializer;
import software.ulpgc.chess.architecture.ports.out.GameSerializer;
import software.ulpgc.chess.architecture.ports.out.GameStore;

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

    public Game require(GameId id) {
        return find(id).orElseThrow(() -> new OperationException(Failure.GAME_NOT_FOUND));
    }

    public boolean save(Game game) {
        return store.save(game.id(), serializer.serialize(game), game.version());
    }
}
