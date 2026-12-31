package software.ulpgc.chess.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.ports.out.GameSerializer;
import software.ulpgc.chess.architecture.ports.out.PositionSerializer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class JsonGameHistorySerializer implements GameSerializer {
    private final Gson gson = new Gson();
    private final MoveNotation notation = new MoveNotation();
    private final PositionSerializer positions;

    public JsonGameHistorySerializer(PositionSerializer positions) {
        this.positions = positions;
    }

    @Override
    public String serialize(Game game) {
        Iterator<Position> iterator = game.iterator();
        String initialPosition = positions.serialize(iterator.next());
        return gson.toJson(new GameHistoryView(
                game.id().value(),
                game.participants().white().value(),
                game.participants().black().value(),
                game.createdAt().toString(),
                initialPosition,
                entriesOf(game.moves(), iterator)
        ));
    }

    private List<HistoryEntry> entriesOf(List<Move> moves, Iterator<Position> positionsAfter) {
        List<HistoryEntry> entries = new ArrayList<>();
        for (Move move : moves)
            entries.add(new HistoryEntry(entries.size() + 1, notation.format(move), positions.serialize(positionsAfter.next())));
        return entries;
    }

    private record GameHistoryView(String id, String white, String black, String createdAt,
                               String initialPosition, List<HistoryEntry> moves) {
    }

    private record HistoryEntry(int number, String move, String position) {
    }
}
