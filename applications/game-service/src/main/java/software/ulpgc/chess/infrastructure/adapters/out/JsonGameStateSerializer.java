package software.ulpgc.chess.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.domain.StatusCalculator;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.ports.out.GameSerializer;
import software.ulpgc.chess.architecture.ports.out.PositionSerializer;

import java.util.Locale;

public class JsonGameStateSerializer implements GameSerializer {
    private final Gson gson = new Gson();
    private final StatusCalculator statusCalculator = new StatusCalculator();
    private final PositionSerializer positions;

    public JsonGameStateSerializer(PositionSerializer positions) {
        this.positions = positions;
    }

    @Override
    public String serialize(Game game) {
        Position position = game.position();
        return gson.toJson(new GameStateView(
                game.id().value(),
                game.participants().white().value(),
                game.participants().black().value(),
                game.createdAt().toString(),
                game.version(),
                nameOf(position.state().side()),
                nameOf(statusCalculator.calculate(position)),
                positions.serialize(position)
        ));
    }

    private String nameOf(Enum<?> value) {
        return value.name().toUpperCase(Locale.ROOT);
    }

    private record GameStateView(String id, String white, String black, String createdAt,
                             int version, String turn, String status, String position) {
    }
}
