package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.model.Match;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.ports.in.AccessInteraction;
import software.ulpgc.chess.architecture.ports.in.GameInteraction;
import software.ulpgc.chess.architecture.ports.in.RoomInteraction;

import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;

public class ChessView extends JPanel {
    private final AccessInteraction access;
    private final RoomInteraction rooms;
    private final GameInteraction games;
    private final int refreshMillis;

    public ChessView(AccessInteraction access, RoomInteraction rooms, GameInteraction games, int refreshMillis) {
        this.access = access;
        this.rooms = rooms;
        this.games = games;
        this.refreshMillis = refreshMillis;
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(1040, 720));
        showAccess("");
    }

    private void showAccess(String message) {
        AccessPanel panel = new AccessPanel(access, this::showLobby);
        panel.showMessage(message);
        show(panel);
    }

    private void showLobby(Session session) {
        show(new LobbyPanel(session, rooms, this::showMatch, () -> leave(session), this::sessionLost));
    }

    private void showMatch(Match match) {
        show(new MatchPanel(match, games, new PromotionDialog(this), refreshMillis,
                () -> showLobby(match.session()), this::sessionLost));
    }

    private void leave(Session session) {
        UiTask.run(access.leave(session), closed -> {}, failure -> {});
        showAccess("");
    }

    private void sessionLost() {
        showAccess(FailureText.of(Failure.INVALID_SESSION));
    }

    private void show(JComponent screen) {
        removeAll();
        add(screen, BorderLayout.CENTER);
        revalidate();
        repaint();
    }
}
