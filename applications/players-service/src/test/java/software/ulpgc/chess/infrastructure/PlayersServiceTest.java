package software.ulpgc.chess.infrastructure;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.chess.infrastructure.adapters.out.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PlayersServiceTest {
    private static final String PASSWORD = "fictional-pass";
    private HttpClient client;
    private Javalin app;

    @BeforeEach
    void startService() {
        InMemoryAccounts accounts = new InMemoryAccounts();
        client = HttpClient.newHttpClient();
        app = new PlayersService("node-test", accounts, accounts.players(), accounts, new Pbkdf2PasswordHasher(1000))
                .createApp().start("127.0.0.1", 0);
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
        assertEquals("node-test", response.headers().firstValue("X-Node").orElseThrow());
    }

    @Test
    void registersAUserAndItsPlayer() throws Exception {
        HttpResponse<String> response = register("alice", PASSWORD);
        assertEquals(201, response.statusCode());
        assertEquals(Set.of("userId", "playerId", "alias"), json(response).keySet());
        assertNotEquals(value(response, "userId"), value(response, "playerId"));
        HttpResponse<String> player = send("GET", "/players/" + value(response, "playerId"), "", "");
        assertEquals("{\"playerId\":\"" + value(response, "playerId") + "\",\"alias\":\"alice\"}", player.body());
    }

    @Test
    void rejectsARepeatedAlias() throws Exception {
        register("alice", PASSWORD);
        assertFailure(409, "ALIAS_TAKEN", register("Alice", "another-pass"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "{", "{}", "{\"alias\":\"alice\"}", "{\"password\":\"fictional-pass\"}",
            "{\"alias\":\"al\",\"password\":\"fictional-pass\"}", "{\"alias\":\"alice\",\"password\":\"short\"}"
    })
    void rejectsIncompleteOrInvalidRegistrations(String body) throws Exception {
        assertFailure(400, "INVALID_REQUEST", send("POST", "/players/users", "", body));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/players/users", "/players/sessions"})
    void ignoresCredentialsInTheUrl(String path) throws Exception {
        register("alice", PASSWORD);
        assertFailure(400, "INVALID_REQUEST", send("POST", path + "?alias=alice&password=" + PASSWORD, "", ""));
        assertFailure(400, "INVALID_REQUEST", send("POST", path + "?password=" + PASSWORD, "", "{\"alias\":\"alice\"}"));
    }

    @Test
    void urlParametersDoNotReplaceTheBody() throws Exception {
        String url = "/players/users?alias=mallory&password=another-pass";
        assertEquals("alice", value(send("POST", url, "", credentials("alice", PASSWORD)), "alias"));
        assertEquals(201, login("alice", PASSWORD).statusCode());
    }

    @Test
    void opensASessionThatIdentifiesThePlayer() throws Exception {
        HttpResponse<String> registration = register("alice", PASSWORD);
        HttpResponse<String> login = login("alice", PASSWORD);
        assertEquals(201, login.statusCode());
        HttpResponse<String> session = send("GET", "/players/sessions/me", value(login, "token"), "");
        assertEquals(200, session.statusCode());
        assertEquals(Set.of("userId", "playerId"), json(session).keySet());
        assertEquals(value(registration, "playerId"), value(session, "playerId"));
    }

    @Test
    void doesNotRevealWhichCredentialIsWrong() throws Exception {
        register("alice", PASSWORD);
        assertFailure(401, "INVALID_CREDENTIALS", login("alice", "another-pass"));
        assertFailure(401, "INVALID_CREDENTIALS", login("alice", "short"));
        assertFailure(401, "INVALID_CREDENTIALS", login("nobody", PASSWORD));
    }

    @Test
    void closesOnlyTheCurrentSession() throws Exception {
        register("alice", PASSWORD);
        String first = value(login("alice", PASSWORD), "token");
        String second = value(login("alice", PASSWORD), "token");
        assertEquals(204, send("DELETE", "/players/sessions/me", first, "").statusCode());
        assertFailure(401, "INVALID_SESSION", send("GET", "/players/sessions/me", first, ""));
        assertFailure(401, "INVALID_SESSION", send("DELETE", "/players/sessions/me", first, ""));
        assertEquals(200, send("GET", "/players/sessions/me", second, "").statusCode());
    }

    @Test
    void deactivatedUserLosesAccessButItsPlayerRemains() throws Exception {
        String player = value(register("alice", PASSWORD), "playerId");
        String token = value(login("alice", PASSWORD), "token");
        assertEquals(204, send("DELETE", "/players/users/me", token, "").statusCode());
        assertFailure(401, "INVALID_SESSION", send("GET", "/players/sessions/me", token, ""));
        assertFailure(401, "INVALID_CREDENTIALS", login("alice", PASSWORD));
        assertEquals("alice", value(send("GET", "/players/" + player, "", ""), "alias"));
    }

    @Test
    void rejectsMissingSessionsAndUnknownPlayers() throws Exception {
        assertFailure(401, "INVALID_SESSION", send("GET", "/players/sessions/me", "", ""));
        assertFailure(401, "INVALID_SESSION", send("DELETE", "/players/users/me", "unknown", ""));
        assertFailure(404, "PLAYER_NOT_FOUND", send("GET", "/players/unknown", "", ""));
    }

    @Test
    void replicasShareSessionsAndKeepThemAfterRestarting(@TempDir Path directory) throws Exception {
        Path database = directory.resolve("players.db");
        startWith(database);
        register("alice", PASSWORD);
        String token = value(login("alice", PASSWORD), "token");
        Javalin first = app;
        startWith(database);
        first.stop();
        assertEquals(200, send("GET", "/players/sessions/me", token, "").statusCode());
        assertEquals(201, login("alice", PASSWORD).statusCode());
    }

    private void startWith(Path file) {
        SqliteDatabase database = SqliteDatabase.at(file);
        app = new PlayersService("node-test", new SqliteUserStore(database), new SqlitePlayerStore(database),
                new SqliteSessionStore(database), new Pbkdf2PasswordHasher(1000)).createApp().start("127.0.0.1", 0);
    }

    private HttpResponse<String> register(String alias, String password) throws Exception {
        return send("POST", "/players/users", "", credentials(alias, password));
    }

    private HttpResponse<String> login(String alias, String password) throws Exception {
        return send("POST", "/players/sessions", "", credentials(alias, password));
    }

    private String credentials(String alias, String password) {
        return "{\"alias\":\"%s\",\"password\":\"%s\"}".formatted(alias, password);
    }

    private void assertFailure(int status, String error, HttpResponse<String> response) {
        assertEquals(status, response.statusCode());
        assertEquals("{\"error\":\"" + error + "\"}", response.body());
    }

    private String value(HttpResponse<String> response, String field) {
        return json(response).get(field).getAsString();
    }

    private JsonObject json(HttpResponse<String> response) {
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private HttpResponse<String> send(String method, String path, String token, String body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.port() + path))
                .method(method, HttpRequest.BodyPublishers.ofString(body));
        if (!token.isEmpty()) builder.header("Authorization", "Bearer " + token);
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
