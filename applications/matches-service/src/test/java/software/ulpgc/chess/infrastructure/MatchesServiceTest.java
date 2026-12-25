package software.ulpgc.chess.infrastructure;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.ports.out.PlayersService;
import software.ulpgc.chess.architecture.ports.out.RoomStore;
import software.ulpgc.chess.infrastructure.adapters.out.InMemoryRoomStore;
import software.ulpgc.chess.infrastructure.adapters.out.SqliteRoomStore;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MatchesServiceTest {
    private final PlayersService players = token -> Optional.of(token)
            .filter(Set.of("alice", "bob", "carol")::contains)
            .map(PlayerId::new);
    private HttpClient client;
    private Javalin app;

    @BeforeEach
    void startService() {
        client = HttpClient.newHttpClient();
        start(new InMemoryRoomStore(), players);
    }

    @AfterEach
    void stopService() {
        client.close();
        app.stop();
    }

    @Test
    void respondsToHealthCheckAndIdentifiesTheNode() throws Exception {
        HttpResponse<String> response = send("GET", "/health", "");
        assertEquals(200, response.statusCode());
        assertEquals("node-test", response.headers().firstValue("X-Node").orElseThrow());
    }

    @Test
    void creatorWaitsWithWhite() throws Exception {
        HttpResponse<String> response = send("POST", "/matches/rooms", "alice");
        assertEquals(201, response.statusCode());
        assertEquals("{\"id\":\"" + idIn(response) + "\",\"status\":\"WAITING\",\"white\":\"alice\"}", response.body());
        assertEquals(response.body(), send("GET", "/matches/rooms/" + idIn(response), "carol").body());
    }

    @Test
    void secondPlayerCompletesTheRoom() throws Exception {
        String id = createRoom();
        HttpResponse<String> response = join(id, "bob");
        assertEquals(200, response.statusCode());
        assertEquals("{\"id\":\"" + id + "\",\"status\":\"READY\",\"white\":\"alice\",\"black\":\"bob\"}", response.body());
        assertEquals(response.body(), send("GET", "/matches/rooms/" + id, "alice").body());
    }

    @Test
    void rejectsPlayersThatCannotJoin() throws Exception {
        String id = createRoom();
        assertFailure(409, "ALREADY_IN_ROOM", join(id, "alice"));
        join(id, "bob");
        assertFailure(409, "ALREADY_IN_ROOM", join(id, "bob"));
        assertFailure(409, "ROOM_FULL", join(id, "carol"));
        assertEquals("bob", json(send("GET", "/matches/rooms/" + id, "carol")).get("black").getAsString());
    }

    @Test
    void acceptsOnlyOneOfTwoSimultaneousPlayers() throws Exception {
        String id = createRoom();
        List<CompletableFuture<HttpResponse<String>>> joins = Stream.of("bob", "carol")
                .map(player -> client.sendAsync(request("POST", "/matches/rooms/" + id + "/join", player), HttpResponse.BodyHandlers.ofString()))
                .toList();
        assertEquals(List.of(200, 409), joins.stream().map(CompletableFuture::join).map(HttpResponse::statusCode).sorted().toList());
    }

    @Test
    void rejectsUnknownRoomsAndSessions() throws Exception {
        assertFailure(404, "ROOM_NOT_FOUND", send("GET", "/matches/rooms/unknown", "alice"));
        assertFailure(404, "ROOM_NOT_FOUND", join("unknown", "alice"));
        assertFailure(401, "INVALID_SESSION", send("POST", "/matches/rooms", ""));
        assertFailure(401, "INVALID_SESSION", send("POST", "/matches/rooms", "nobody"));
        assertFailure(401, "INVALID_SESSION", join(createRoom(), "nobody"));
    }

    @Test
    void recoversRoomsAfterRestarting(@TempDir Path directory) throws Exception {
        Path database = directory.resolve("matches.db");
        restart(SqliteRoomStore.at(database), players);
        String id = createRoom();
        restart(SqliteRoomStore.at(database), players);
        assertEquals(200, join(id, "bob").statusCode());
    }

    @Test
    void reportsUnavailablePlayersService() throws Exception {
        restart(new InMemoryRoomStore(), token -> {
            throw new OperationException(Failure.SERVICE_UNAVAILABLE);
        });
        assertFailure(503, "SERVICE_UNAVAILABLE", send("POST", "/matches/rooms", "alice"));
    }

    private void start(RoomStore store, PlayersService players) {
        app = new MatchesService("node-test", store, players).createApp().start("127.0.0.1", 0);
    }

    private void restart(RoomStore store, PlayersService players) {
        app.stop();
        start(store, players);
    }

    private String createRoom() throws Exception {
        return idIn(send("POST", "/matches/rooms", "alice"));
    }

    private HttpResponse<String> join(String id, String player) throws Exception {
        return send("POST", "/matches/rooms/" + id + "/join", player);
    }

    private void assertFailure(int status, String error, HttpResponse<String> response) {
        assertEquals(status, response.statusCode());
        assertEquals("{\"error\":\"" + error + "\"}", response.body());
    }

    private String idIn(HttpResponse<String> response) {
        return json(response).get("id").getAsString();
    }

    private JsonObject json(HttpResponse<String> response) {
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private HttpResponse<String> send(String method, String path, String token) throws Exception {
        return client.send(request(method, path, token), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest request(String method, String path, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port() + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        return token.isEmpty() ? builder.build() : builder.header("Authorization", "Bearer " + token).build();
    }
}
