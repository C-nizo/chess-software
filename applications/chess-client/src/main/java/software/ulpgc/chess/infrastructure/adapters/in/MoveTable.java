package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.PieceType;

import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

class MoveTable extends JTable {
    private static final int NUMBER_WIDTH = 50;
    private static final int ROW_HEIGHT = 26;
    private int moveCount = 0;

    MoveTable(IntConsumer onStepSelected) {
        super(new DefaultTableModel(0, 3));
        setName("moves");
        setFont(new Font(Font.MONOSPACED, Font.PLAIN, 15));
        setForeground(Theme.TEXT);
        setSelectionBackground(Theme.ACCENT);
        setSelectionForeground(Color.WHITE);
        setRowHeight(ROW_HEIGHT);
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 0));
        setTableHeader(null);
        setFillsViewportHeight(true);
        setCellSelectionEnabled(true);
        setFocusable(false);
        getColumnModel().getColumn(0).setMaxWidth(NUMBER_WIDTH);
        ignoreDefaultMouseSelection();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                stepAt(rowAtPoint(event.getPoint()), columnAtPoint(event.getPoint())).forEach(onStepSelected);
            }
        });
    }

    void showMoves(List<Move> played) {
        moveCount = played.size();
        DefaultTableModel rows = (DefaultTableModel) getModel();
        rows.setRowCount(0);
        for (int i = 0; i < moveCount; i += 2) {
            String reply = i + 1 < moveCount ? textOf(played.get(i + 1)) : "";
            rows.addRow(new Object[]{"%3d.".formatted(i / 2 + 1), textOf(played.get(i)), reply});
        }
        scrollToRow(rows.getRowCount() - 1);
    }

    void highlight(int step) {
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (step == 0) clearSelection();
        else changeSelection((step - 1) / 2, (step - 1) % 2 + 1, false, false);
        scrollToRow(Math.max(0, (step - 1) / 2));
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }

    private IntStream stepAt(int row, int column) {
        return IntStream.of(row * 2 + column).filter(step -> row >= 0 && column > 0 && step <= moveCount);
    }

    private void scrollToRow(int row) {
        scrollRectToVisible(getCellRect(row, 0, true));
    }

    private void ignoreDefaultMouseSelection() {
        Stream.of(getMouseListeners()).forEach(this::removeMouseListener);
        Stream.of(getMouseMotionListeners()).forEach(this::removeMouseMotionListener);
    }

    private String textOf(Move move) {
        return move.from().value() + "-" + move.to().value() + move.promotion().map(this::promotionText).orElse("");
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
