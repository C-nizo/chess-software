package software.ulpgc.chess.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.ports.out.PlayerStore;
import software.ulpgc.chess.architecture.ports.out.SessionStore;
import software.ulpgc.chess.architecture.ports.out.UserStore;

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

class AccountStoresTest {
    @TempDir
    static Path directory;
    private static int databases = 0;

    private final Player player = new Player(new PlayerId("player-1"), new Alias("Alice"));
    private final User user = new User(new UserId("user-1"), player.id(), new PasswordHash("hash"), true);

    record Stores(UserStore users, PlayerStore players, SessionStore sessions) {
    }

    static Stream<Stores> stores() {
        InMemoryAccounts memory = new InMemoryAccounts();
        return Stream.of(new Stores(memory, memory.players(), memory), sqliteAt(newDatabase()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void registersTheUserWithItsPlayer(Stores stores) {
        assertTrue(stores.users().register(user, player));
        assertEquals(Optional.of(user), stores.users().find(new Alias("Alice")));
        assertEquals(Optional.of(player), stores.players().find(player.id()));
        assertEquals(Optional.empty(), stores.users().find(new Alias("Bob")));
        assertEquals(Optional.empty(), stores.players().find(new PlayerId("unknown")));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void aliasesAreUniqueIgnoringCase(Stores stores) {
        stores.users().register(user, player);
        assertFalse(registerAnother(stores, "2", "ALICE"));
        assertEquals(Optional.of(user), stores.users().find(new Alias("alice")));
        assertEquals(Optional.empty(), stores.players().find(new PlayerId("player-2")));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void sessionsLastUntilTheyAreClosed(Stores stores) {
        stores.users().register(user, player);
        Session session = Session.openedBy(user);
        Session other = Session.openedBy(user);
        stores.sessions().open(session);
        stores.sessions().open(other);
        assertEquals(Optional.of(session), stores.sessions().findActive(session.token()));
        stores.sessions().close(session.token());
        assertEquals(Optional.empty(), stores.sessions().findActive(session.token()));
        assertEquals(Optional.of(other), stores.sessions().findActive(other.token()));
    }

    @ParameterizedTest
    @MethodSource("stores")
    void deactivatingTheUserKeepsThePlayer(Stores stores) {
        stores.users().register(user, player);
        Session session = Session.openedBy(user);
        stores.sessions().open(session);
        stores.users().deactivate(user.id());
        assertFalse(stores.users().find(player.alias()).orElseThrow().isActive());
        assertEquals(Optional.empty(), stores.sessions().findActive(session.token()));
        assertEquals(Optional.of(player), stores.players().find(player.id()));
        assertFalse(registerAnother(stores, "2", "Alice"));
    }

    @Test
    void replicasShareAccountsAndSessions() {
        Path database = newDatabase();
        Stores first = sqliteAt(database);
        Stores second = sqliteAt(database);
        first.users().register(user, player);
        Session session = Session.openedBy(user);
        first.sessions().open(session);
        assertEquals(Optional.of(session), second.sessions().findActive(session.token()));
        second.sessions().close(session.token());
        assertEquals(Optional.empty(), first.sessions().findActive(session.token()));
    }

    @Test
    void replicasAcceptOnlyOneOfManySimultaneousRegistrations() throws Exception {
        Path database = newDatabase();
        List<Stores> replicas = List.of(sqliteAt(database), sqliteAt(database));
        List<Callable<Boolean>> registrations = IntStream.range(0, 8)
                .<Callable<Boolean>>mapToObj(i -> () -> registerAnother(replicas.get(i % 2), "n" + i, "Alice"))
                .toList();
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            int accepted = 0;
            for (Future<Boolean> registration : executor.invokeAll(registrations)) if (registration.get()) accepted++;
            assertEquals(1, accepted);
        }
    }

    private boolean registerAnother(Stores stores, String suffix, String alias) {
        Player another = new Player(new PlayerId("player-" + suffix), new Alias(alias));
        return stores.users().register(new User(new UserId("user-" + suffix), another.id(), new PasswordHash("hash"), true), another);
    }

    private static Stores sqliteAt(Path file) {
        SqliteDatabase database = SqliteDatabase.at(file);
        return new Stores(new SqliteUserStore(database), new SqlitePlayerStore(database), new SqliteSessionStore(database));
    }

    private static Path newDatabase() {
        return directory.resolve("data-" + databases++).resolve("players.db");
    }
}
