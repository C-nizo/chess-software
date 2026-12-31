package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.ports.out.GameStore;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryGameStore implements GameStore {
    private final Map<GameId, Entry> games = new HashMap<>();

    @Override
    public synchronized Optional<String> load(GameId id) {
        return Optional.ofNullable(games.get(id)).map(Entry::serializedGame);
    }

    @Override
    public synchronized boolean save(GameId id, String serializedGame, int version) {
        int current = games.containsKey(id) ? games.get(id).version() : -1;
        if (current != version - 1) return false;
        games.put(id, new Entry(serializedGame, version));
        return true;
    }

    private record Entry(String serializedGame, int version) {
    }
}
