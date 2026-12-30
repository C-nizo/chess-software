package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.ports.in.GameInteraction;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.util.List;
import java.util.Optional;

class MatchPanel extends JPanel {
    private final Match match;
    private final GameInteraction games;
    private final PromotionChooser promotions;
    private final Runnable onSessionLost;
    private final BoardPanel board;
    private final MatchSidebar sidebar;
    private final ReplayControls controls = new ReplayControls(this::showReplay);
    private final Timer polling;
    private Optional<GameState> shownState = Optional.empty();
    private Optional<Square> selected = Optional.empty();
    private List<Destination> destinations = List.of();
    private Optional<GameHistory> history = Optional.empty();
    private Optional<Replay> replay = Optional.empty();
    private PlayerNames names = new PlayerNames("blancas", "negras");
    private boolean hasNames = false;
    private boolean isOpen = true;
    private boolean isMoving = false;
    private boolean hasRefreshFailed = false;

    MatchPanel(Match match, GameInteraction games, PromotionChooser promotions, int refreshMillis,
               Runnable onLeave, Runnable onSessionLost) {
        this.match = match;
        this.games = games;
        this.promotions = promotions;
        this.onSessionLost = onSessionLost;
        this.board = new BoardPanel(BoardView.empty(bottom()), this::squarePressed);
        this.sidebar = new MatchSidebar(match, controls, onLeave);
        this.polling = new Timer(refreshMillis, event -> refresh());
        this.polling.setRepeats(false);
        setLayout(new BorderLayout(20, 0));
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        add(board, BorderLayout.CENTER);
        add(sidebar, BorderLayout.EAST);
        sidebar.showStatus(StatusText.waiting(match));
        refresh();
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        close();
    }

    void close() {
        isOpen = false;
        polling.stop();
    }

    void squarePressed(Square square) {
        if (isMoving) return;
        sidebar.showNotice("");
        destinationAt(square).ifPresentOrElse(this::moveTo, () -> select(square));
    }

    private void refresh() {
        UiTask.run(games.refresh(match), this::refreshed, this::refreshFailed);
    }

    private void refreshed(Optional<GameState> state) {
        if (!isOpen) return;
        if (hasRefreshFailed) sidebar.showNotice("");
        hasRefreshFailed = false;
        state.ifPresent(this::show);
        polling.restart();
    }

    private void refreshFailed(Failure failure) {
        if (!isOpen) return;
        if (failure == Failure.INVALID_SESSION) {
            onSessionLost.run();
            return;
        }
        hasRefreshFailed = true;
        sidebar.showNotice(FailureText.of(failure) + " Reintentando…");
        polling.restart();
    }

    private void show(GameState state) {
        if (shownState.isEmpty() || shownState.get().version() < state.version()) display(state);
        loadDetails(state);
    }

    private void loadDetails(GameState state) {
        if (!hasNames) UiTask.run(games.namesIn(state), this::showNames, failure -> {});
        if (knownMoveCount() < state.version()) UiTask.run(games.historyOf(match), this::showHistory, failure -> {});
    }

    private void display(GameState state) {
        shownState = Optional.of(state);
        clearSelection();
        sidebar.showStatus(StatusText.of(match, state, names));
        paintBoard();
        startReplay();
    }

    private void showNames(PlayerNames names) {
        this.names = names;
        hasNames = true;
        sidebar.showNames(names);
        shownState.ifPresent(state -> sidebar.showStatus(StatusText.of(match, state, names)));
    }

    private void showHistory(GameHistory received) {
        if (received.size() <= knownMoveCount()) return;
        history = Optional.of(received);
        sidebar.showMoves(received.moves());
        paintBoard();
        startReplay();
    }

    private void startReplay() {
        if (shownState.filter(this::isReadyToReplay).isEmpty()) return;
        history.map(Replay::atTheEndOf).ifPresent(controls::show);
    }

    private boolean isReadyToReplay(GameState state) {
        return state.status().isFinished() && knownMoveCount() == state.version();
    }

    private void showReplay(Replay replay) {
        this.replay = Optional.of(replay);
        sidebar.highlightMove(replay.step());
        paintBoard();
    }

    private int knownMoveCount() {
        return history.map(GameHistory::size).orElse(0);
    }

    private Optional<Destination> destinationAt(Square square) {
        return destinations.stream().filter(destination -> destination.to().equals(square)).findFirst();
    }

    private void select(Square square) {
        clearSelection();
        if (shownState.filter(state -> match.canMoveFrom(state, square)).isPresent()) {
            selected = Optional.of(square);
            UiTask.run(games.destinationsFrom(match, square), found -> showDestinations(square, found), this::actionFailed);
        }
        paintBoard();
    }

    private void showDestinations(Square from, List<Destination> found) {
        if (!selected.equals(Optional.of(from))) return;
        destinations = found;
        if (found.isEmpty()) sidebar.showNotice("Esa pieza no tiene movimientos válidos.");
        paintBoard();
    }

    private void moveTo(Destination destination) {
        GameState seenState = shownState.orElseThrow();
        Square from = selected.orElseThrow();
        if (destination.promotions().isEmpty()) {
            move(seenState, new Move(from, destination.to(), Optional.empty()));
            return;
        }
        promotions.choose(destination.promotions())
                .ifPresent(piece -> move(seenState, new Move(from, destination.to(), Optional.of(piece))));
    }

    private void move(GameState seenState, Move move) {
        isMoving = true;
        clearSelection();
        paintBoard();
        UiTask.run(games.move(match, seenState, move), this::moved, this::moveFailed);
    }

    private void moved(GameState state) {
        isMoving = false;
        show(state);
    }

    private void moveFailed(Failure failure) {
        isMoving = false;
        actionFailed(failure);
    }

    private void actionFailed(Failure failure) {
        if (!isOpen) return;
        if (failure == Failure.INVALID_SESSION) onSessionLost.run();
        else sidebar.showNotice(FailureText.of(failure));
    }

    private void clearSelection() {
        selected = Optional.empty();
        destinations = List.of();
    }

    private void paintBoard() {
        shownState.map(state -> replay.map(currentReplay -> replayView(state, currentReplay)).orElseGet(() -> liveView(state)))
                .ifPresent(board::show);
    }

    private BoardView liveView(GameState state) {
        return new BoardView(state.board(), bottom(), selected, destinations, lastMove(state), checkedKing(state));
    }

    private BoardView replayView(GameState state, Replay replay) {
        Optional<Square> checkedKing = replay.isAtEnd() ? checkedKing(state) : Optional.empty();
        return new BoardView(replay.board(), bottom(), Optional.empty(), List.of(), replay.lastMove(), checkedKing);
    }

    private Optional<Move> lastMove(GameState state) {
        return history.filter(known -> known.size() == state.version()).map(Replay::atTheEndOf).flatMap(Replay::lastMove);
    }

    private Optional<Square> checkedKing(GameState state) {
        boolean isChecked = state.status() == GameStatus.Check || state.status() == GameStatus.Checkmate;
        return isChecked ? state.board().kingOf(state.turn()) : Optional.empty();
    }

    private Side bottom() {
        return match.side().orElse(Side.White);
    }
}
