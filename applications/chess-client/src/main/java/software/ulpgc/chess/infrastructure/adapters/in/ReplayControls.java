package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.Replay;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

class ReplayControls extends JPanel {
    private final Consumer<Replay> onChange;
    private final JLabel progress = Theme.label("", Font.PLAIN, 14, Theme.TEXT);
    private final FlatButton first = button("«", "replay-first", "Posición inicial", "HOME", Replay::first);
    private final FlatButton previous = button("‹", "replay-previous", "Movimiento anterior", "LEFT", Replay::previous);
    private final FlatButton next = button("›", "replay-next", "Movimiento siguiente", "RIGHT", Replay::next);
    private final FlatButton last = button("»", "replay-last", "Posición final", "END", Replay::last);
    private Optional<Replay> replay = Optional.empty();

    ReplayControls(Consumer<Replay> onChange) {
        this.onChange = onChange;
        setLayout(new BorderLayout(0, 6));
        setOpaque(false);
        setVisible(false);
        progress.setName("replay-progress");
        add(progress, BorderLayout.NORTH);
        JPanel buttons = Theme.transparent(new JPanel(new GridLayout(1, 0, 6, 0)));
        buttons.add(first);
        buttons.add(previous);
        buttons.add(next);
        buttons.add(last);
        add(buttons, BorderLayout.CENTER);
    }

    void show(Replay replay) {
        this.replay = Optional.of(replay);
        progress.setText(replay.isAtStart()
                ? "Posición inicial"
                : "Movimiento " + replay.step() + " de " + replay.history().size());
        first.setEnabled(!replay.isAtStart());
        previous.setEnabled(!replay.isAtStart());
        next.setEnabled(!replay.isAtEnd());
        last.setEnabled(!replay.isAtEnd());
        setVisible(true);
        onChange.accept(replay);
    }

    void jumpTo(int step) {
        replay.map(current -> current.at(step)).ifPresent(this::show);
    }

    private FlatButton button(String text, String name, String description, String key, UnaryOperator<Replay> navigation) {
        FlatButton button = FlatButton.secondary(text, name);
        button.setToolTipText(description);
        button.getAccessibleContext().setAccessibleName(description);
        button.addActionListener(event -> replay.map(navigation).ifPresent(this::show));
        registerKeyboardAction(event -> button.doClick(), KeyStroke.getKeyStroke(key), JComponent.WHEN_IN_FOCUSED_WINDOW);
        return button;
    }
}
