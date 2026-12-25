package software.ulpgc.chess.infrastructure;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.ports.out.GameStore;
import software.ulpgc.chess.architecture.ports.out.MatchesService;
import software.ulpgc.chess.architecture.ports.out.PlayersService;
import software.ulpgc.chess.infrastructure.adapters.out.InMemoryGameStore;
import software.ulpgc.chess.infrastructure.adapters.out.SqliteGameStore;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class GameServiceTest {
    private static final PlayerId ALICE = new PlayerId("alice");
    private static final PlayerId BOB = new PlayerId("bob");
    private static final Map<String, PlayerId> SESSIONS = Map.of(
            "alice-token", ALICE, "bob-token", BOB, "carol-token", new PlayerId("carol"));
    private static final Map<String, Room> ROOMS = Map.of(
            "ready", new Room(ALICE, Optional.of(BOB)), "waiting", new Room(ALICE, Optional.empty()));

    private final PlayersService players = token -> Optional.ofNullable(SESSIONS.get(token));
    private final MatchesService matches = (id, token) -> Optional.ofNullable(ROOMS.get(id.value()));
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-25T10:00:00Z"), ZoneOffset.UTC);
    private HttpClient client;
    private Javalin app;

    @BeforeEach
    void startService() {
        client = HttpClient.newHttpClient();
        start(new InMemoryGameStore(), players);
    }

    @AfterEach
    void stopService() {
        client.close();
        app.stop();
    }

    @Test
    void respondsToHealthCheckAndIdentifiesTheNode() throws Exception {
        HttpResponse<String> response = send("GET", "/health", "", "");
        assertEquals(200, response.statusCode());
        assertEquals("OK", response.body());
        assertEquals("node-test", response.headers().firstValue("X-Node").orElseThrow());
        assertEquals(404, send("GET", "/unknown", "", "").statusCode());
    }

    @Test
    void createsTheGameOnlyOnce() throws Exception {
        HttpResponse<String> created = create("ready", "alice");
        assertEquals(201, created.statusCode());
        assertEquals(json("{'id':'ready','white':'alice','black':'bob','createdAt':'2026-12-25T10:00:00Z','version':0,"
                + "'turn':'WHITE','status':'ACTIVE','position':'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1'}"), json(created));
        move("alice", "e2", "e4", 0);
        HttpResponse<String> repeated = create("ready", "bob");
        assertEquals(200, repeated.statusCode());
        assertEquals(1, json(repeated).get("version").getAsInt());
    }

    @ParameterizedTest
    @CsvSource({
            "ready, carol, 403, NOT_A_PARTICIPANT",
            "waiting, alice, 409, ROOM_NOT_READY",
            "missing, alice, 404, ROOM_NOT_FOUND",
            "ready, nobody, 401, INVALID_SESSION"
    })
    void rejectsInvalidCreations(String room, String player, int status, String error) throws Exception {
        assertFailure(status, error, create(room, player));
        assertFailure(404, "GAME_NOT_FOUND", send("GET", "/games/" + room, "alice", ""));
    }

    @Test
    void playersMoveInTurns() throws Exception {
        create("ready", "alice");
        JsonObject first = json(move("alice", "e2", "e4", 0));
        assertEquals(1, first.get("version").getAsInt());
        assertEquals("BLACK", first.get("turn").getAsString());
        assertEquals(200, move("bob", "e7", "e5", 1).statusCode());
        JsonObject seenByAlice = json(send("GET", "/games/ready", "alice", ""));
        assertEquals("rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2", seenByAlice.get("position").getAsString());
    }

    @Test
    void rejectedMovesDoNotChangeTheGame() throws Exception {
        create("ready", "alice");
        move("alice", "e2", "e4", 0);
        String before = send("GET", "/games/ready", "alice", "").body();
        assertFailure(409, "NOT_YOUR_TURN", move("alice", "d2", "d4", 1));
        assertFailure(409, "VERSION_CONFLICT", move("bob", "e7", "e5", 0));
        assertFailure(409, "ILLEGAL_MOVE", move("bob", "e7", "e4", 1));
        assertFailure(401, "INVALID_SESSION", move("nobody", "e7", "e5", 1));
        assertEquals(before, send("GET", "/games/ready", "alice", "").body());
    }

    @Test
    void spectatorsWatchTheGameButCannotMove() throws Exception {
        create("ready", "alice");
        move("alice", "e2", "e4", 0);
        assertEquals(1, json(send("GET", "/games/ready", "carol", "")).get("version").getAsInt());
        assertEquals(200, send("GET", "/games/ready/history", "carol", "").statusCode());
        assertFailure(403, "NOT_A_PARTICIPANT", move("carol", "e7", "e5", 1));
        String forged = "{\"from\":\"e7\",\"to\":\"e5\",\"expectedVersion\":1,\"token\":\"bob-token\",\"player\":\"bob\"}";
        assertFailure(403, "NOT_A_PARTICIPANT", send("POST", "/games/ready/moves", "carol", forged));
        assertFailure(401, "INVALID_SESSION", send("POST", "/games/ready/moves", "", forged));
        assertEquals(1, json(send("GET", "/games/ready", "carol", "")).get("version").getAsInt());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "{", "[]", "{}",
            "{\"from\":\"e2\",\"to\":\"e4\"}",
            "{\"from\":\"e2\",\"to\":\"e9\",\"expectedVersion\":0}",
            "{\"from\":\"e2\",\"to\":\"e4\",\"expectedVersion\":\"x\"}",
            "{\"from\":{},\"to\":\"e4\",\"expectedVersion\":0}",
            "{\"from\":\"e2\",\"to\":\"e4\",\"expectedVersion\":0,\"promotion\":\"queen\"}"
    })
    void rejectsIncompleteOrMalformedMoves(String body) throws Exception {
        create("ready", "alice");
        assertFailure(400, "INVALID_REQUEST", send("POST", "/games/ready/moves", "alice", body));
    }

    @Test
    void listsLegalDestinations() throws Exception {
        create("ready", "alice");
        assertEquals(json("{'version':0,'destinations':[{'to':'e3','promotions':[]},{'to':'e4','promotions':[]}]}"),
                json(send("GET", "/games/ready/legal-moves?from=e2", "alice", "")));
        assertFailure(400, "INVALID_REQUEST", send("GET", "/games/ready/legal-moves", "alice", ""));
        assertFailure(400, "INVALID_REQUEST", send("GET", "/games/ready/legal-moves?from=z9", "alice", ""));
    }

    @Test
    void finishesTheGameWithCheckmateAndKeepsItsHistory() throws Exception {
        create("ready", "alice");
        move("alice", "f2", "f3", 0);
        move("bob", "e7", "e5", 1);
        move("alice", "g2", "g4", 2);
        assertEquals("CHECKMATE", json(move("bob", "d8", "h4", 3)).get("status").getAsString());
        assertFailure(409, "GAME_FINISHED", move("alice", "a2", "a3", 4));
        JsonObject history = json(send("GET", "/games/ready/history", "bob", ""));
        List<String> moves = history.getAsJsonArray("moves").asList().stream()
                .map(entry -> entry.getAsJsonObject().get("move").getAsString()).toList();
        assertEquals(List.of("f2f3", "e7e5", "g2g4", "d8h4"), moves);
    }

    @Test
    void acceptsOnlyOneOfTwoSimultaneousMoves() throws Exception {
        create("ready", "alice");
        CompletableFuture<HttpResponse<String>> first = client.sendAsync(moveRequest("alice", "e2", "e4", 0), HttpResponse.BodyHandlers.ofString());
        CompletableFuture<HttpResponse<String>> second = client.sendAsync(moveRequest("alice", "d2", "d4", 0), HttpResponse.BodyHandlers.ofString());
        assertEquals(List.of(200, 409), List.of(first.join().statusCode(), second.join().statusCode()).stream().sorted().toList());
        assertEquals(1, json(send("GET", "/games/ready", "alice", "")).get("version").getAsInt());
    }

    @Test
    void recoversTheGameAfterRestarting(@TempDir Path directory) throws Exception {
        Path database = directory.resolve("games.db");
        restart(SqliteGameStore.at(database), players);
        create("ready", "alice");
        move("alice", "e2", "e4", 0);
        String before = send("GET", "/games/ready/history", "alice", "").body();
        restart(SqliteGameStore.at(database), players);
        assertEquals(before, send("GET", "/games/ready/history", "alice", "").body());
        assertFailure(409, "ILLEGAL_MOVE", move("bob", "e7", "e4", 1));
        assertEquals(200, move("bob", "e7", "e5", 1).statusCode());
    }

    @Test
    void reportsUnavailableDependencies() throws Exception {
        restart(new InMemoryGameStore(), token -> {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        });
        assertFailure(503, "SERVICE_UNAVAILABLE", create("ready", "alice"));
    }

    private void start(GameStore store, PlayersService players) {
        app = new GameService("node-test", store, players, matches, clock).createApp().start("127.0.0.1", 0);
    }

    private void restart(GameStore store, PlayersService players) {
        app.stop();
        start(store, players);
    }

    private void assertFailure(int status, String error, HttpResponse<String> response) {
        assertEquals(status, response.statusCode());
        assertEquals(json("{'error':'" + error + "'}"), json(response));
    }

    private JsonObject json(HttpResponse<String> response) {
        return json(response.body());
    }

    private JsonObject json(String value) {
        return JsonParser.parseString(value.replace('\'', '"')).getAsJsonObject();
    }

    private HttpResponse<String> create(String room, String player) throws Exception {
        return send("PUT", "/games/" + room, player, "");
    }

    private HttpResponse<String> move(String player, String from, String to, int version) throws Exception {
        return client.send(moveRequest(player, from, to, version), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest moveRequest(String player, String from, String to, int version) {
        return request("POST", "/games/ready/moves", player,
                "{\"from\":\"%s\",\"to\":\"%s\",\"expectedVersion\":%d}".formatted(from, to, version));
    }

    private HttpResponse<String> send(String method, String path, String player, String body) throws IOException, InterruptedException {
        return client.send(request(method, path, player, body), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest request(String method, String path, String player, String body) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port() + path))
                .method(method, HttpRequest.BodyPublishers.ofString(body));
        return player.isEmpty() ? builder.build() : builder.header("Authorization", "Bearer " + player + "-token").build();
    }
}
