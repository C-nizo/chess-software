package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.Match;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.PieceType;
import software.ulpgc.chess.architecture.model.PlayerNames;
import software.ulpgc.chess.architecture.model.Side;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.List;
import java.util.stream.Stream;

class MatchSidebar extends JPanel {
    private static final int WIDTH = 270;
    private final WrappingText status = new WrappingText("status", WIDTH, Font.BOLD, 19, Theme.TEXT);
    private final WrappingText notice = new WrappingText("notice", WIDTH, Font.PLAIN, 14, Theme.ERROR);
    private final JLabel white = Theme.label("Blancas: —", Font.PLAIN, 15, Theme.TEXT);
    private final JLabel black = Theme.label("Negras: —", Font.PLAIN, 15, Theme.TEXT);
    private final DefaultListModel<String> moves = new DefaultListModel<>();
    private final JList<String> moveList = new JList<>(moves);

    MatchSidebar(Match match, ReplayControls controls, Runnable onLeave) {
        setLayout(new BorderLayout(0, 16));
        Theme.card(this);
        setPreferredSize(new Dimension(WIDTH + 58, 0));
        add(summary(match), BorderLayout.NORTH);
        add(history(controls), BorderLayout.CENTER);
        FlatButton leave = FlatButton.secondary("Volver al inicio", "back");
        leave.addActionListener(event -> onLeave.run());
        add(leave, BorderLayout.SOUTH);
    }

    void showStatus(String text) {
        status.setText(text);
        revalidate();
    }

    void showNotice(String text) {
        notice.setText(text);
        revalidate();
    }

    void showNames(PlayerNames names) {
        white.setText("Blancas: " + names.white());
        black.setText("Negras: " + names.black());
    }

    void showMoves(List<Move> played) {
        moves.clear();
        for (int i = 0; i < played.size(); i += 2) {
            String reply = i + 1 < played.size() ? textOf(played.get(i + 1)) : "";
            moves.addElement("%3d.  %-9s %s".formatted(i / 2 + 1, textOf(played.get(i)), reply));
        }
        moveList.ensureIndexIsVisible(moves.size() - 1);
    }

    void highlightMove(int step) {
        validate();
        if (step == 0) moveList.clearSelection();
        else moveList.setSelectedIndex((step - 1) / 2);
        moveList.ensureIndexIsVisible(Math.max(0, (step - 1) / 2));
    }

    private JPanel summary(Match match) {
        JPanel summary = Theme.transparent(new JPanel());
        summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));
        summary.add(Theme.label("Código de sala", Font.PLAIN, 13, Theme.MUTED));
        summary.add(codeRow(match.code().value()));
        summary.add(Box.createVerticalStrut(12));
        JLabel role = Theme.label(roleIn(match), Font.BOLD, 14, Theme.ACCENT);
        role.setName("role");
        summary.add(role);
        summary.add(Box.createVerticalStrut(14));
        summary.add(status);
        summary.add(Box.createVerticalStrut(14));
        summary.add(white);
        summary.add(Box.createVerticalStrut(2));
        summary.add(black);
        summary.add(Box.createVerticalStrut(10));
        summary.add(notice);
        return summary;
    }

    private JPanel codeRow(String code) {
        JPanel row = Theme.transparent(new JPanel(new BorderLayout()));
        JLabel value = Theme.label(code, Font.BOLD, 22, Theme.TEXT);
        value.setName("room-code");
        FlatButton copy = FlatButton.secondary("Copiar", "copy");
        copy.addActionListener(event -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(code), null));
        row.add(value, BorderLayout.WEST);
        row.add(copy, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(WIDTH, copy.getPreferredSize().height));
        return row;
    }

    private JPanel history(ReplayControls controls) {
        moveList.setName("moves");
        moveList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
        moveList.setFocusable(false);
        Stream.of(moveList.getMouseListeners()).forEach(moveList::removeMouseListener);
        Stream.of(moveList.getMouseMotionListeners()).forEach(moveList::removeMouseMotionListener);
        moveList.setForeground(Theme.TEXT);
        JScrollPane scroll = new JScrollPane(moveList);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        JPanel panel = Theme.transparent(new JPanel(new BorderLayout(0, 6)));
        panel.add(Theme.label("Movimientos", Font.BOLD, 14, Theme.TEXT), BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(controls, BorderLayout.SOUTH);
        return panel;
    }

    private String roleIn(Match match) {
        return match.side()
                .map(side -> side == Side.White ? "Juegas con blancas" : "Juegas con negras")
                .orElse("Observando: no puedes mover");
    }

    private String textOf(Move move) {
        return move.from().name() + "-" + move.to().name() + move.promotion().map(this::promotionText).orElse("");
    }

    private String promotionText(PieceType type) {
        return switch (type) {
            case Queen -> "=D";
            case Rook -> "=T";
            case Bishop -> "=A";
            case Knight -> "=C";
            case King, Pawn -> "";
        };
    }
}
