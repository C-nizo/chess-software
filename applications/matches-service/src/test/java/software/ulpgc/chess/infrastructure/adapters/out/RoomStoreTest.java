package software.ulpgc.chess.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomId;
import software.ulpgc.chess.architecture.ports.out.RoomStore;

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

class RoomStoreTest {
    @TempDir
    static Path directory;
    private static int databases = 0;

    private final PlayerId bob = new PlayerId("bob");
    private final Room room = Room.createdBy(new PlayerId("alice"));

    static Stream<RoomStore> stores() {
        return Stream.of(new InMemoryRoomStore(), SqliteRoomStore.at(newDatabase()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void findsCreatedRooms(RoomStore store) {
        store.create(room);
        assertEquals(Optional.of(room), store.find(room.id()));
        assertEquals(Optional.empty(), store.find(new RoomId("unknown")));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void blackIsOccupiedOnlyOnce(RoomStore store) {
        store.create(room);
        assertTrue(store.occupyBlack(room.id(), bob));
        assertFalse(store.occupyBlack(room.id(), new PlayerId("carol")));
        assertFalse(store.occupyBlack(new RoomId("unknown"), bob));
        assertEquals(Optional.of(room.joinedBy(bob)), store.find(room.id()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void acceptsOnlyOneOfManySimultaneousPlayers(RoomStore store) throws Exception {
        store.create(room);
        List<Callable<Boolean>> joins = IntStream.range(0, 8)
                .<Callable<Boolean>>mapToObj(i -> () -> store.occupyBlack(room.id(), new PlayerId("player-" + i)))
                .toList();
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            int accepted = 0;
            for (Future<Boolean> join : executor.invokeAll(joins)) if (join.get()) accepted++;
            assertEquals(1, accepted);
        }
    }

    @Test
    void sqliteKeepsRoomsAfterReopeningTheDatabase() {
        Path database = newDatabase();
        SqliteRoomStore.at(database).create(room);
        assertEquals(Optional.of(room), SqliteRoomStore.at(database).find(room.id()));
    }

    private static Path newDatabase() {
        return directory.resolve("data-" + databases++).resolve("matches.db");
    }
}
