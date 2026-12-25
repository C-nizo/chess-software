package software.ulpgc.chess.infrastructure.adapters.out;

import com.google.gson.Gson;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Promotion;
import software.ulpgc.chess.architecture.ports.out.LegalMovesSerializer;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import static java.util.stream.Collectors.*;

public class JsonLegalMovesSerializer implements LegalMovesSerializer {
    private final Gson gson = new Gson();

    @Override
    public String serialize(Game game, List<Move> moves) {
        return gson.toJson(new LegalMovesView(game.version(), destinationsIn(moves)));
    }

    private List<Destination> destinationsIn(List<Move> moves) {
        Map<String, List<String>> promotions = moves.stream()
                .collect(groupingBy(move -> move.to().value(), TreeMap::new, flatMapping(this::promotionIn, toList())));
        return promotions.entrySet().stream()
                .map(entry -> new Destination(entry.getKey(), entry.getValue()))
                .toList();
    }

    private Stream<String> promotionIn(Move move) {
        return move.promotion().map(Promotion::symbol).map(String::valueOf).stream();
    }

    private record LegalMovesView(int version, List<Destination> destinations) {
    }

    private record Destination(String to, List<String> promotions) {
    }
}
