package software.ulpgc.chess.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.domain.GameFactory;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.model.Participants;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.ports.out.GameDeserializer;
import software.ulpgc.chess.architecture.ports.out.PositionDeserializer;

import java.time.Instant;

public class JsonGameDeserializer implements GameDeserializer {
    private final Gson gson = new Gson();
    private final MoveNotation notation = new MoveNotation();
    private final PositionDeserializer positions;
    private final GameFactory factory;

    public JsonGameDeserializer(PositionDeserializer positions, GameFactory factory) {
        this.positions = positions;
        this.factory = factory;
    }

    @Override
    public Game deserialize(String value) {
        StoredGame storedGame = gson.fromJson(value, StoredGame.class);
        return factory.restore(
                new GameId(storedGame.id()),
                new Participants(new PlayerId(storedGame.white()), new PlayerId(storedGame.black())),
                Instant.parse(storedGame.createdAt()),
                positions.deserialize(storedGame.initialPosition()),
                storedGame.moves().stream().map(notation::parse).toList()
        );
    }
}
