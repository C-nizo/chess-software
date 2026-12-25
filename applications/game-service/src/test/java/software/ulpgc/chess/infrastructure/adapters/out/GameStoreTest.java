package software.ulpgc.chess.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.ports.out.GameStore;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class GameStoreTest {
    @TempDir
    static Path directory;
    private static int databases = 0;

    private final GameId id = new GameId("room-1");

    static Stream<GameStore> stores() {
        return Stream.of(new InMemoryGameStore(), SqliteGameStore.at(newDatabase()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void returnsNothingForAnUnknownGame(GameStore store) {
        assertEquals(Optional.empty(), store.load(id));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void savesConsecutiveVersions(GameStore store) {
        assertTrue(store.save(id, "initial", 0));
        assertTrue(store.save(id, "first", 1));
        assertEquals(Optional.of("first"), store.load(id));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void rejectsVersionsThatDoNotFollowTheStoredOne(GameStore store) {
        assertFalse(store.save(id, "unknown", 1));
        store.save(id, "initial", 0);
        store.save(id, "first", 1);
        assertFalse(store.save(id, "again", 0));
        assertFalse(store.save(id, "late", 1));
        assertFalse(store.save(id, "early", 3));
        assertEquals(Optional.of("first"), store.load(id));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void acceptsOnlyOneOfManySimultaneousSaves(GameStore store) throws Exception {
        store.save(id, "initial", 0);
        List<Callable<Boolean>> saves = IntStream.range(0, 8)
                .<Callable<Boolean>>mapToObj(i -> () -> store.save(id, "move-" + i, 1))
                .toList();
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            int accepted = 0;
            for (Future<Boolean> save : executor.invokeAll(saves)) if (save.get()) accepted++;
            assertEquals(1, accepted);
        }
    }

    @Test
    void sqliteKeepsGamesAfterReopeningTheDatabase() {
        Path database = newDatabase();
        SqliteGameStore.at(database).save(id, "initial", 0);
        assertEquals(Optional.of("initial"), SqliteGameStore.at(database).load(id));
    }

    private static Path newDatabase() {
        return directory.resolve("data-" + databases++).resolve("games.db");
    }
}
