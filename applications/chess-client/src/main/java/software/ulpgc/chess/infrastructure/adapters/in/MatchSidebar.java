package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.Match;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.PlayerNames;
import software.ulpgc.chess.architecture.model.Side;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.List;

class MatchSidebar extends JPanel {
    private static final int WIDTH = 270;
    private final WrappingText status = new WrappingText("status", WIDTH, Font.BOLD, 19, Theme.TEXT);
    private final WrappingText notice = new WrappingText("notice", WIDTH, Font.PLAIN, 14, Theme.ERROR);
    private final JLabel white = Theme.label("Blancas: —", Font.PLAIN, 15, Theme.TEXT);
    private final JLabel black = Theme.label("Negras: —", Font.PLAIN, 15, Theme.TEXT);
    private final MoveTable moveTable;

    MatchSidebar(Match match, ReplayControls controls, Runnable onLeave) {
        this.moveTable = new MoveTable(controls::jumpTo);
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
        moveTable.showMoves(played);
    }

    void highlightMove(int step) {
        validate();
        moveTable.highlight(step);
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
        JScrollPane scroll = new JScrollPane(moveTable);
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
}
