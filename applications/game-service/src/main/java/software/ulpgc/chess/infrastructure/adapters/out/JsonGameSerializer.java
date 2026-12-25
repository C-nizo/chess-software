package software.ulpgc.chess.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.ports.out.GameSerializer;
import software.ulpgc.chess.architecture.ports.out.PositionSerializer;

public class JsonGameSerializer implements GameSerializer {
    private final Gson gson = new Gson();
    private final MoveNotation notation = new MoveNotation();
    private final PositionSerializer positions;

    public JsonGameSerializer(PositionSerializer positions) {
        this.positions = positions;
    }

    @Override
    public String serialize(Game game) {
        return gson.toJson(new StoredGame(
                game.id().value(),
                game.participants().white().value(),
                game.participants().black().value(),
                game.createdAt().toString(),
                positions.serialize(game.initialPosition()),
                game.moves().stream().map(notation::format).toList()
        ));
    }
}
