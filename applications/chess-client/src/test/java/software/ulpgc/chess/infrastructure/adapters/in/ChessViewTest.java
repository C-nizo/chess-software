package software.ulpgc.chess.infrastructure.adapters.in;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.operations.AccessOperation;
import software.ulpgc.chess.architecture.operations.FakeChessService;
import software.ulpgc.chess.architecture.operations.GameOperation;
import software.ulpgc.chess.architecture.operations.RoomOperation;

import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.architecture.operations.FakeChessService.*;

class ChessViewTest {
    private static final int REFRESH_MILLIS = 20;
    private final FakeChessService service = new FakeChessService();
    private final List<MatchPanel> panels = new ArrayList<>();

    @AfterEach
    void closePanels() throws Exception {
        onScreen(() -> {
            panels.forEach(MatchPanel::close);
            return null;
        });
    }

    @Test
    void createsAnAccountAndResumesTheRoomWithItsCode() throws Exception {
        ChessView view = onScreen(() -> new ChessView(new AccessOperation(service), new RoomOperation(service), new GameOperation(service), 60_000));
        type(view, "alias", "alice");
        type(view, "password", "fictional-pass");
        click(view, "register");
        waitUntil(() -> has(view, "create"));
        click(view, "create");
        waitUntil(() -> has(view, "room-code"));
        assertEquals(CODE.value(), textOf(view, "room-code"));
        click(view, "back");
        type(view, "code", CODE.value());
        click(view, "enter");
        waitUntil(() -> has(view, "role"));
        assertEquals("Juegas con blancas", textOf(view, "role"));
        assertEquals(0, onScreen(service::joins));
    }

    @Test
    void explainsAccessErrors() throws Exception {
        ChessView view = onScreen(() -> new ChessView(new AccessOperation(service), new RoomOperation(service), new GameOperation(service), 60_000));
        type(view, "alias", "alice");
        type(view, "password", "wrong-password");
        click(view, "enter");
        waitUntil(() -> textOf(view, "access-message").equals(FailureText.of(Failure.INVALID_CREDENTIALS)));
    }

    @Test
    void playsBySelectingAPieceAndItsDestination() throws Exception {
        MatchPanel panel = panelFor("alice");
        waitUntil(() -> textOf(panel, "status").equals("Es tu turno."));
        press(panel, "e2");
        waitUntil(() -> viewOf(panel).isDestination(Square.at("e3")));
        press(panel, "e3");
        waitUntil(() -> textOf(panel, "status").equals("Turno de bob."));
        waitUntil(() -> movesIn(panel) == 1 && viewOf(panel).isLastMove(Square.at("e3")));
        assertEquals(List.of(new Move(Square.at("e2"), Square.at("e3"), Optional.empty())), onScreen(service::moves));
    }

    @Test
    void receivesTheOpponentMoves() throws Exception {
        MatchPanel white = panelFor("alice");
        MatchPanel black = panelFor("bob");
        waitUntil(() -> textOf(black, "status").equals("Turno de alice."));
        press(white, "e2");
        waitUntil(() -> viewOf(white).isDestination(Square.at("e3")));
        press(white, "e3");
        waitUntil(() -> textOf(black, "status").equals("Es tu turno."));
        assertEquals(Side.Black, viewOf(black).bottomSide());
    }

    @Test
    void watcherCannotSelectPieces() throws Exception {
        service.setGame(initialState());
        MatchPanel panel = panelFor("carol");
        waitUntil(() -> textOf(panel, "status").equals("Turno de alice."));
        press(panel, "e2");
        press(panel, "e3");
        assertEquals(Optional.empty(), viewOf(panel).selectedSquare());
        assertEquals(List.of(), onScreen(service::moves));
        assertEquals("Observando: no puedes mover", textOf(panel, "role"));
    }

    @Test
    void asksForThePromotionPiece() throws Exception {
        FakeChessService promoting = promotingService();
        MatchPanel panel = panelFor("alice", promoting);
        waitUntil(() -> textOf(panel, "status").equals("Es tu turno."));
        press(panel, "e2");
        waitUntil(() -> viewOf(panel).isDestination(Square.at("e3")));
        press(panel, "e3");
        waitUntil(() -> !promoting.moves().isEmpty());
        assertEquals(Optional.of(PieceType.Knight), onScreen(promoting::moves).getFirst().promotion());
    }

    @Test
    void sendsTheVersionOfThePositionOnScreen() throws Exception {
        FakeChessService promoting = promotingService();
        Match match = matchFor("alice", promoting);
        MatchPanel panel = panelFor(match, promoting, 60_000, options -> {
            GameState unseen = new GameState(new PlayerId("alice"), new PlayerId("bob"), 2, Side.White, GameStatus.Active, initialState().board());
            promoting.setGame(unseen);
            match.update(unseen);
            return Optional.of(options.getFirst());
        });
        waitUntil(() -> textOf(panel, "status").equals("Es tu turno."));
        press(panel, "e2");
        waitUntil(() -> viewOf(panel).isDestination(Square.at("e3")));
        press(panel, "e3");
        waitUntil(() -> textOf(panel, "notice").equals(FailureText.of(Failure.VERSION_CONFLICT)));
        assertEquals(List.of(), onScreen(promoting::moves));
    }

    @Test
    void replaysFinishedGamesWithoutChangingThem() throws Exception {
        MatchPanel panel = panelFor("alice");
        playTwoMoves(panel);
        assertFalse(isVisible(panel, "replay-next"));
        onScreen(() -> {
            service.finishWith(GameStatus.Checkmate);
            return null;
        });
        MatchPanel watcher = panelFor("carol");
        waitUntil(() -> isVisible(watcher, "replay-previous"));
        assertEquals("Movimiento 2 de 2", textOf(watcher, "replay-progress"));
        assertFalse(find(watcher, "replay-next").isEnabled());
        click(watcher, "replay-previous");
        assertTrue(viewOf(watcher).board().pieceAt(Square.at("e7")).isPresent());
        assertTrue(viewOf(watcher).isLastMove(Square.at("e3")));
        press(watcher, "e7");
        assertTrue(viewOf(watcher).board().pieceAt(Square.at("e7")).isPresent());
        click(watcher, "replay-first");
        assertEquals("Posición inicial", textOf(watcher, "replay-progress"));
        assertEquals(initialState().board(), viewOf(watcher).board());
        Thread.sleep(5 * REFRESH_MILLIS);
        assertEquals(initialState().board(), viewOf(watcher).board());
        click(watcher, "replay-next");
        click(watcher, "replay-last");
        assertEquals("Movimiento 2 de 2", textOf(watcher, "replay-progress"));
        assertEquals(2, onScreen(service::moves).size());
    }

    @Test
    void jumpsToTheMovePressedInTheHistory() throws Exception {
        MatchPanel panel = panelFor("alice");
        playTwoMoves(panel);
        pressMove(panel, 0, 1);
        assertEquals(-1, onScreen(() -> tableIn(panel).getSelectedRow()));
        onScreen(() -> {
            service.finishWith(GameStatus.Checkmate);
            return null;
        });
        MatchPanel watcher = panelFor("carol");
        waitUntil(() -> isVisible(watcher, "replay-previous"));
        assertSelected(watcher, 0, 2);
        pressMove(watcher, 0, 1);
        assertEquals("Movimiento 1 de 2", textOf(watcher, "replay-progress"));
        assertTrue(viewOf(watcher).isLastMove(Square.at("e3")));
        assertTrue(viewOf(watcher).board().pieceAt(Square.at("e7")).isPresent());
        assertSelected(watcher, 0, 1);
        pressMove(watcher, 0, 2);
        assertEquals("Movimiento 2 de 2", textOf(watcher, "replay-progress"));
        assertTrue(viewOf(watcher).isLastMove(Square.at("e8")));
        assertSelected(watcher, 0, 2);
        pressMove(watcher, 0, 0);
        assertSelected(watcher, 0, 2);
        click(watcher, "replay-previous");
        assertSelected(watcher, 0, 1);
        click(watcher, "replay-first");
        assertEquals(-1, onScreen(() -> tableIn(watcher).getSelectedRow()));
    }

    @Test
    void ignoresTheEmptyReplyOfTheLastRow() throws Exception {
        List<Integer> steps = new ArrayList<>();
        onScreen(() -> {
            MoveTable table = new MoveTable(steps::add);
            table.setSize(270, 200);
            table.doLayout();
            Move move = new Move(Square.at("e2"), Square.at("e3"), Optional.empty());
            table.showMoves(List.of(move, move, move));
            Stream.of(1, 2).forEach(column -> pressCell(table, 1, column));
            pressCell(table, 0, 2);
            return null;
        });
        assertEquals(List.of(3, 2), steps);
    }

    @Test
    void recoversFromLostConnections() throws Exception {
        MatchPanel panel = panelFor("alice");
        waitUntil(() -> textOf(panel, "status").equals("Es tu turno."));
        onScreen(() -> {
            service.failWith(Failure.CONNECTION_FAILED);
            return null;
        });
        waitUntil(() -> textOf(panel, "notice").startsWith("No hay conexión con el servidor."));
        onScreen(() -> {
            service.recover();
            return null;
        });
        waitUntil(() -> textOf(panel, "notice").isEmpty());
    }

    @Test
    void closedPanelsStopAsking() throws Exception {
        MatchPanel panel = panelFor("alice");
        waitUntil(() -> service.gameRequests() > 1);
        onScreen(() -> {
            panel.close();
            return null;
        });
        Thread.sleep(3 * REFRESH_MILLIS);
        int requests = onScreen(service::gameRequests);
        Thread.sleep(10 * REFRESH_MILLIS);
        assertEquals(requests, onScreen(service::gameRequests));
    }

    @Test
    void boardFacesThePlayer() throws Exception {
        assertEquals(Optional.of(Square.at("a8")), squareAtOrigin(Side.White));
        assertEquals(Optional.of(Square.at("h1")), squareAtOrigin(Side.Black));
    }

    private Optional<Square> squareAtOrigin(Side bottom) throws Exception {
        return onScreen(() -> {
            BoardPanel board = new BoardPanel(BoardView.empty(bottom), square -> {});
            board.setSize(640, 640);
            assertEquals(Optional.empty(), board.squareAt(-1, 5));
            assertEquals(Optional.empty(), board.squareAt(640, 5));
            return board.squareAt(5, 5);
        });
    }

    private MatchPanel panelFor(String alias) throws Exception {
        return panelFor(alias, service);
    }

    private FakeChessService promotingService() {
        return new FakeChessService() {
            @Override
            public CompletableFuture<List<Destination>> findDestinations(Session session, RoomCode code, Square from) {
                return CompletableFuture.completedFuture(
                        List.of(new Destination(Square.at("e3"), List.of(PieceType.Queen, PieceType.Knight))));
            }
        };
    }

    private MatchPanel panelFor(String alias, FakeChessService service) throws Exception {
        return panelFor(matchFor(alias, service), service, REFRESH_MILLIS, options -> Optional.of(options.getLast()));
    }

    private Match matchFor(String alias, FakeChessService service) throws Exception {
        return onScreen(() -> {
            service.setRoom("alice", "bob");
            Session session = sessionOf(alias);
            RoomOperation rooms = new RoomOperation(service);
            return (alias.equals("carol") ? rooms.watch(session, CODE.value()) : rooms.enter(session, CODE.value())).join();
        });
    }

    private MatchPanel panelFor(Match match, FakeChessService service, int refreshMillis, PromotionChooser promotions) throws Exception {
        return onScreen(() -> {
            MatchPanel panel = new MatchPanel(match, new GameOperation(service), promotions, refreshMillis, () -> {}, () -> {});
            panels.add(panel);
            return panel;
        });
    }

    private JTable tableIn(MatchPanel panel) {
        return (JTable) find(panel, "moves");
    }

    private void assertSelected(MatchPanel panel, int row, int column) throws Exception {
        assertEquals(List.of(row, column), onScreen(() -> List.of(tableIn(panel).getSelectedRow(), tableIn(panel).getSelectedColumn())));
    }

    private void pressMove(MatchPanel panel, int row, int column) throws Exception {
        onScreen(() -> {
            JTable table = tableIn(panel);
            table.setSize(270, 200);
            table.doLayout();
            pressCell(table, row, column);
            return null;
        });
    }

    private void pressCell(JTable table, int row, int column) {
        Rectangle cell = table.getCellRect(row, column, true);
        table.dispatchEvent(new MouseEvent(table, MouseEvent.MOUSE_PRESSED, 0, 0,
                (int) cell.getCenterX(), (int) cell.getCenterY(), 1, false, MouseEvent.BUTTON1));
    }

    private void playTwoMoves(MatchPanel white) throws Exception {
        MatchPanel black = panelFor("bob");
        waitUntil(() -> textOf(white, "status").equals("Es tu turno."));
        press(white, "e2");
        waitUntil(() -> viewOf(white).isDestination(Square.at("e3")));
        press(white, "e3");
        waitUntil(() -> textOf(black, "status").equals("Es tu turno."));
        press(black, "e7");
        waitUntil(() -> viewOf(black).isDestination(Square.at("e8")));
        press(black, "e8");
        waitUntil(() -> textOf(white, "status").equals("Es tu turno.") && movesIn(white) == 1);
    }

    private boolean isVisible(MatchPanel panel, String name) {
        Component component = find(panel, name);
        while (component != panel && component.isVisible()) component = component.getParent();
        return component == panel;
    }

    private void press(MatchPanel panel, String square) throws Exception {
        onScreen(() -> {
            panel.squarePressed(Square.at(square));
            return null;
        });
    }

    private void type(Container view, String name, String text) throws Exception {
        onScreen(() -> {
            ((JTextComponent) find(view, name)).setText(text);
            return null;
        });
    }

    private void click(Container view, String name) throws Exception {
        onScreen(() -> {
            ((AbstractButton) find(view, name)).doClick(0);
            return null;
        });
    }

    private BoardView viewOf(MatchPanel panel) {
        return ((BoardPanel) find(panel, "board")).view();
    }

    private int movesIn(MatchPanel panel) {
        return tableIn(panel).getRowCount();
    }

    private String textOf(Container view, String name) {
        return find(view, name) instanceof JLabel label ? label.getText() : ((JTextComponent) find(view, name)).getText();
    }

    private boolean has(Container view, String name) {
        return componentsIn(view).anyMatch(component -> name.equals(component.getName()));
    }

    private Component find(Container view, String name) {
        return componentsIn(view).filter(component -> name.equals(component.getName())).findFirst().orElseThrow();
    }

    private Stream<Component> componentsIn(Component component) {
        return component instanceof Container container
                ? Stream.concat(Stream.of(component), Stream.of(container.getComponents()).flatMap(this::componentsIn))
                : Stream.of(component);
    }

    private void waitUntil(BooleanSupplier condition) throws Exception {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            while (!onScreen(condition::getAsBoolean)) Thread.sleep(5);
        });
    }

    private <T> T onScreen(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
