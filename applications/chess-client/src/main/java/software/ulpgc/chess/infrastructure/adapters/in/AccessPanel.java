package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.Credentials;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.ports.in.AccessInteraction;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;

class AccessPanel extends JPanel {
    private static final int WIDTH = 340;
    private final JTextField alias = Theme.field(new JTextField(22), "alias");
    private final JPasswordField password = Theme.field(new JPasswordField(22), "password");
    private final FlatButton enter = FlatButton.primary("Iniciar sesión", "enter");
    private final FlatButton register = FlatButton.secondary("Crear cuenta", "register");
    private final WrappingText message = new WrappingText("access-message", WIDTH, Font.PLAIN, 14, Theme.ERROR);
    private final Consumer<Session> onEntered;

    AccessPanel(AccessInteraction access, Consumer<Session> onEntered) {
        this.onEntered = onEntered;
        setLayout(new GridBagLayout());
        setBackground(Theme.BACKGROUND);
        add(content());
        enter.addActionListener(event -> submit(access::enter));
        register.addActionListener(event -> submit(access::register));
        password.addActionListener(event -> enter.doClick());
        alias.addActionListener(event -> password.requestFocusInWindow());
    }

    void showMessage(String text) {
        message.setText(text);
    }

    private JPanel content() {
        JPanel card = Theme.card(new JPanel());
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(Theme.label("Ajedrez", Font.BOLD, 30, Theme.TEXT));
        card.add(Theme.label("Entra para jugar u observar una partida", Font.PLAIN, 14, Theme.MUTED));
        card.add(Box.createVerticalStrut(24));
        card.add(labelFor("Alias", alias));
        card.add(alias);
        card.add(Box.createVerticalStrut(14));
        card.add(labelFor("Contraseña", password));
        card.add(password);
        card.add(Box.createVerticalStrut(20));
        JPanel buttons = Theme.transparent(new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)));
        buttons.add(enter);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(register);
        card.add(buttons);
        card.add(Box.createVerticalStrut(14));
        card.add(message);
        return card;
    }

    private JLabel labelFor(String text, JTextField field) {
        JLabel label = Theme.label(text, Font.BOLD, 13, Theme.TEXT);
        label.setLabelFor(field);
        return label;
    }

    private void submit(Function<Credentials, CompletableFuture<Session>> action) {
        Credentials credentials = new Credentials(alias.getText().strip(), new String(password.getPassword()));
        setBusy(true);
        showMessage("");
        UiTask.run(action.apply(credentials), this::entered, failure -> {
            setBusy(false);
            showMessage(FailureText.of(failure));
        });
    }

    private void entered(Session session) {
        setBusy(false);
        password.setText("");
        onEntered.accept(session);
    }

    private void setBusy(boolean busy) {
        enter.setEnabled(!busy);
        register.setEnabled(!busy);
    }
}
