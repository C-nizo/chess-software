package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.model.Match;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.ports.in.RoomInteraction;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

class LobbyPanel extends JPanel {
    private static final int WIDTH = 400;
    private final JTextField code = Theme.field(new JTextField(16), "code");
    private final FlatButton create = FlatButton.primary("Crear sala", "create");
    private final FlatButton enter = FlatButton.primary("Entrar o continuar", "enter");
    private final FlatButton watch = FlatButton.secondary("Observar", "watch");
    private final FlatButton leave = FlatButton.secondary("Cerrar sesión", "leave");
    private final WrappingText message = new WrappingText("lobby-message", WIDTH, Font.PLAIN, 14, Theme.ERROR);
    private final Consumer<Match> onMatchOpened;
    private final Runnable onSessionLost;

    LobbyPanel(Session session, RoomInteraction rooms, Consumer<Match> onMatchOpened, Runnable onLeave, Runnable onSessionLost) {
        this.onMatchOpened = onMatchOpened;
        this.onSessionLost = onSessionLost;
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);
        add(header(session), BorderLayout.NORTH);
        add(content(), BorderLayout.CENTER);
        create.addActionListener(event -> open(rooms.create(session)));
        enter.addActionListener(event -> open(rooms.enter(session, code.getText())));
        watch.addActionListener(event -> open(rooms.watch(session, code.getText())));
        code.addActionListener(event -> enter.doClick());
        leave.addActionListener(event -> onLeave.run());
    }

    private JPanel header(Session session) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));
        header.add(Theme.label("Hola, " + session.alias(), Font.BOLD, 18, Theme.TEXT), BorderLayout.WEST);
        header.add(leave, BorderLayout.EAST);
        return header;
    }

    private JPanel content() {
        JPanel column = Theme.transparent(new JPanel());
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.add(section("Nueva partida", "Crea una sala, comparte su código y juega con blancas.", create));
        column.add(Box.createVerticalStrut(18));
        column.add(codeSection());
        column.add(Box.createVerticalStrut(14));
        column.add(message);
        JPanel center = Theme.transparent(new JPanel(new GridBagLayout()));
        center.add(column);
        return center;
    }

    private JPanel codeSection() {
        JPanel section = section("Tengo un código", "Únete a una sala o recupera la partida que ya jugabas en ella.");
        JLabel label = Theme.label("Código de sala", Font.BOLD, 13, Theme.TEXT);
        label.setLabelFor(code);
        section.add(label);
        section.add(code);
        section.add(Box.createVerticalStrut(14));
        section.add(row(enter, watch));
        return section;
    }

    private JPanel section(String title, String description, FlatButton... buttons) {
        JPanel card = Theme.card(new JPanel());
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        WrappingText text = new WrappingText("description", WIDTH, Font.PLAIN, 14, Theme.MUTED);
        text.setText(description);
        card.add(Theme.label(title, Font.BOLD, 20, Theme.TEXT));
        card.add(Box.createVerticalStrut(4));
        card.add(text);
        card.add(Box.createVerticalStrut(14));
        if (buttons.length > 0) card.add(row(buttons));
        return card;
    }

    private JPanel row(FlatButton... buttons) {
        JPanel row = Theme.transparent(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        for (FlatButton button : buttons) {
            row.add(button);
            row.add(Box.createHorizontalStrut(10));
        }
        return row;
    }

    private void open(CompletableFuture<Match> match) {
        setBusy(true);
        message.setText("");
        UiTask.run(match, this::opened, this::failed);
    }

    private void opened(Match match) {
        setBusy(false);
        onMatchOpened.accept(match);
    }

    private void failed(Failure failure) {
        setBusy(false);
        if (failure == Failure.INVALID_SESSION) onSessionLost.run();
        else message.setText(FailureText.of(failure));
    }

    private void setBusy(boolean busy) {
        List.of(create, enter, watch, leave).forEach(button -> button.setEnabled(!busy));
    }
}
