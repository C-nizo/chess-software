package software.ulpgc.chess.infrastructure.adapters.out;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class HttpServicesTest {
    private HttpServer server;
    private HttpClient http;
    private JsonServiceClient client;
    private String received;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
        http = HttpClient.newHttpClient();
        client = new JsonServiceClient(http, "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stopServer() {
        http.close();
        server.stop(0);
    }

    @Test
    void obtainsThePlayerOfASession() {
        respond(200, "{\"userId\":\"user-1\",\"playerId\":\"player-1\"}");
        assertEquals(Optional.of(new PlayerId("player-1")), new HttpPlayersService(client).playerWith("abc"));
        assertEquals("GET /api/players/sessions/me Bearer abc", received);
    }

    @Test
    void obtainsNoPlayerWhenTheSessionIsInvalid() {
        respond(401, "{}");
        assertEquals(Optional.empty(), new HttpPlayersService(client).playerWith("abc"));
    }

    @Test
    void obtainsAReadyRoom() {
        respond(200, "{\"id\":\"room 1\",\"white\":\"player-1\",\"black\":\"player-2\"}");
        Room expected = new Room(new PlayerId("player-1"), Optional.of(new PlayerId("player-2")));
        assertEquals(Optional.of(expected), new HttpMatchesService(client).roomOf(new GameId("room 1"), "abc"));
        assertEquals("GET /api/matches/rooms/room%201 Bearer abc", received);
    }

    @Test
    void obtainsAWaitingRoom() {
        respond(200, "{\"id\":\"room\",\"white\":\"player-1\"}");
        Room room = new HttpMatchesService(client).roomOf(new GameId("room"), "abc").orElseThrow();
        assertEquals(Optional.empty(), room.participants());
    }

    @Test
    void obtainsNoRoomWhenItDoesNotExist() {
        respond(404, "{}");
        assertEquals(Optional.empty(), new HttpMatchesService(client).roomOf(new GameId("room"), "abc"));
    }

    @Test
    void reportsUnavailableServices() {
        respond(502, "<html>");
        assertUnavailable(() -> new HttpPlayersService(client).playerWith("abc"));
        server.removeContext("/");
        respond(200, "<html>");
        assertUnavailable(() -> new HttpPlayersService(client).playerWith("abc"));
        server.stop(0);
        assertUnavailable(() -> new HttpPlayersService(client).playerWith("abc"));
    }

    private void assertUnavailable(Executable executable) {
        assertEquals(Failure.SERVICE_UNAVAILABLE, assertThrows(OperationException.class, executable).failure());
    }

    private void respond(int status, String body) {
        server.createContext("/", exchange -> {
            received = exchange.getRequestMethod() + " " + exchange.getRequestURI().getRawPath()
                    + " " + exchange.getRequestHeaders().getFirst("Authorization");
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }
}
