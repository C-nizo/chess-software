package software.ulpgc.chess.infrastructure.adapters.out;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ServiceException;
import software.ulpgc.chess.architecture.model.*;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

class HttpChessServiceTest {
    private static final String GAME = """
            {"id":"K7M2QX4B","white":"p1","black":"p2","version":3,"turn":"BLACK","status":"CHECK",\
            "position":"4k3/P7/8/8/8/8/8/4K2R b K - 0 1"}""";
    private final Session session = new Session("secret-token", new PlayerId("p1"), "alice");
    private final RoomCode code = new RoomCode("K7M2QX4B");
    private HttpClient client;
    private HttpServer server;
    private HttpChessService service;
    private int status = 200;
    private String response = "";
    private String request;
    private String requestBody;
    private String authorization;
    private String contentType;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            request = exchange.getRequestMethod() + " " + exchange.getRequestURI();
            requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            contentType = exchange.getRequestHeaders().getFirst("Content-Type");
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = HttpClient.newHttpClient();
        service = new HttpChessService(new JsonHttpClient(client, "http://127.0.0.1:" + server.getAddress().getPort()));
    }

    @AfterEach
    void stopServer() {
        client.close();
        server.stop(0);
    }

    @Test
    void sendsCredentialsOnlyInTheBody() {
        Credentials credentials = new Credentials("alice", "fictional-pass");
        response = "{\"playerId\":\"p1\",\"alias\":\"alice\"}";
        service.register(credentials).join();
        assertRequest("POST /api/players/users", "{\"alias\":\"alice\",\"password\":\"fictional-pass\"}");
        response = "{\"token\":\"secret-token\",\"playerId\":\"p1\"}";
        assertEquals(session, service.openSession(credentials).join());
        assertRequest("POST /api/players/sessions", "{\"alias\":\"alice\",\"password\":\"fictional-pass\"}");
        assertNull(authorization);
    }

    @Test
    void closesTheSession() {
        status = 204;
        service.closeSession(session).join();
        assertRequest("DELETE /api/players/sessions/me", "");
        assertEquals("Bearer secret-token", authorization);
    }

    @Test
    void readsRooms() {
        response = "{\"id\":\"K7M2QX4B\",\"white\":\"p1\"}";
        assertEquals(new Room(code, new PlayerId("p1"), Optional.empty()), service.createRoom(session).join());
        assertRequest("POST /api/matches/rooms", "");
        response = "{\"id\":\"K7M2QX4B\",\"white\":\"p1\",\"black\":\"p2\"}";
        assertTrue(service.joinRoom(session, code).join().isReady());
        assertRequest("POST /api/matches/rooms/K7M2QX4B/join", "");
        assertTrue(service.findRoom(session, code).join().isReady());
        assertRequest("GET /api/matches/rooms/K7M2QX4B", "");
    }

    @Test
    void readsGames() {
        response = GAME;
        GameState state = service.startGame(session, code).join();
        assertRequest("PUT /api/games/K7M2QX4B", "");
        assertEquals(3, state.version());
        assertEquals(Side.Black, state.turn());
        assertEquals(GameStatus.Check, state.status());
        assertEquals(4, state.board().pieces().size());
        assertEquals(Optional.of(new Piece(Side.White, PieceType.Pawn)), state.board().pieceAt(Square.at("a7")));
        assertEquals(Optional.of(new Piece(Side.White, PieceType.Rook)), state.board().pieceAt(Square.at("h1")));
        assertEquals(Optional.of(Square.at("e8")), state.board().kingOf(Side.Black));
        assertEquals(state, service.findGame(session, code).join());
        assertRequest("GET /api/games/K7M2QX4B", "");
    }

    @Test
    void sendsMovesWithTheExpectedVersion() {
        response = GAME;
        service.move(session, code, new Move(Square.at("e2"), Square.at("e4"), Optional.empty()), 2).join();
        assertRequest("POST /api/games/K7M2QX4B/moves", "{\"from\":\"e2\",\"to\":\"e4\",\"expectedVersion\":2}");
        service.move(session, code, new Move(Square.at("a7"), Square.at("a8"), Optional.of(PieceType.Knight)), 2).join();
        assertTrue(requestBody.contains("\"promotion\":\"n\""));
    }

    @Test
    void readsDestinationsAndHistory() {
        response = "{\"destinations\":[{\"to\":\"a8\",\"promotions\":[\"q\",\"n\"]},{\"to\":\"b8\",\"promotions\":[]}]}";
        assertEquals(List.of(
                new Destination(Square.at("a8"), List.of(PieceType.Queen, PieceType.Knight)),
                new Destination(Square.at("b8"), List.of())
        ), service.findDestinations(session, code, Square.at("a7")).join());
        assertRequest("GET /api/games/K7M2QX4B/legal-moves?from=a7", "");
        response = """
                {"initialPosition":"4k3/P7/8/8/8/8/8/4K3 w - - 0 1","moves":[\
                {"number":1,"move":"a7a8q","position":"Q3k3/8/8/8/8/8/8/4K3 b - - 0 1"},\
                {"number":2,"move":"e8e7","position":"Q7/4k3/8/8/8/8/8/4K3 w - - 1 2"}]}""";
        GameHistory history = service.findHistory(session, code).join();
        assertRequest("GET /api/games/K7M2QX4B/history", "");
        assertEquals(List.of(
                new Move(Square.at("a7"), Square.at("a8"), Optional.of(PieceType.Queen)),
                new Move(Square.at("e8"), Square.at("e7"), Optional.empty())
        ), history.moves());
        assertEquals(Optional.of(new Piece(Side.White, PieceType.Pawn)), history.initialBoard().pieceAt(Square.at("a7")));
        assertEquals(Optional.of(new Piece(Side.White, PieceType.Queen)), history.playedMoves().getFirst().board().pieceAt(Square.at("a8")));
        assertEquals(Optional.of(Square.at("e7")), history.playedMoves().getLast().board().kingOf(Side.Black));
    }

    @ParameterizedTest
    @CsvSource({
            "401, INVALID_SESSION, INVALID_SESSION",
            "409, VERSION_CONFLICT, VERSION_CONFLICT",
            "503, SERVICE_UNAVAILABLE, SERVICE_UNAVAILABLE",
            "500, INTERNAL_ERROR, UNEXPECTED"
    })
    void translatesServiceErrors(int status, String error, Failure expected) {
        this.status = status;
        this.response = "{\"error\":\"" + error + "\"}";
        assertFailure(expected, service.findGame(session, code));
    }

    @Test
    void translatesResponsesThatDoNotComeFromTheServices() {
        status = 502;
        response = "<html>Bad Gateway</html>";
        assertFailure(Failure.SERVICE_UNAVAILABLE, service.findGame(session, code));
        status = 200;
        assertFailure(Failure.UNEXPECTED, service.findGame(session, code));
    }

    @Test
    void reportsLostConnections() {
        server.stop(0);
        assertFailure(Failure.CONNECTION_FAILED, service.findGame(session, code));
    }

    private void assertRequest(String request, String body) {
        assertEquals(request, this.request);
        assertEquals(body, requestBody);
        assertEquals(body.isEmpty() ? null : "application/json", contentType);
    }

    private void assertFailure(Failure failure, CompletableFuture<?> result) {
        assertEquals(failure, ServiceException.failureOf(assertThrows(CompletionException.class, result::join)));
    }
}
