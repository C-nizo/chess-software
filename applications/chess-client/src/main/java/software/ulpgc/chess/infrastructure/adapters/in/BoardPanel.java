package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.Piece;
import software.ulpgc.chess.architecture.model.PieceType;
import software.ulpgc.chess.architecture.model.Side;
import software.ulpgc.chess.architecture.model.Square;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.Optional;
import java.util.function.Consumer;

import static software.ulpgc.chess.architecture.model.Square.BOARD_SIZE;

class BoardPanel extends JPanel {
    private static final Color SELECTED = new Color(0x7FA650);
    private static final Color LAST_MOVE = new Color(0xD9C25B);
    private static final Color CHECKED = new Color(0xD9685B);
    private static final Color DESTINATION = new Color(0x2F, 0x6B, 0x4F, 0xB0);
    private static final Color WHITE_PIECE = new Color(0xFFFDF7);
    private static final Color BLACK_PIECE = new Color(0x24211F);
    private BoardView view;

    BoardPanel(BoardView view, Consumer<Square> onSquarePressed) {
        this.view = view;
        setName("board");
        setOpaque(false);
        setPreferredSize(new Dimension(600, 600));
        setMinimumSize(new Dimension(320, 320));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                squareAt(event.getX(), event.getY()).ifPresent(onSquarePressed);
            }
        });
    }

    void show(BoardView view) {
        this.view = view;
        repaint();
    }

    BoardView view() {
        return view;
    }

    Optional<Square> squareAt(int x, int y) {
        int column = Math.floorDiv(x - leftMargin(), cellSize());
        int row = Math.floorDiv(y - topMargin(), cellSize());
        if (column < 0 || column >= BOARD_SIZE || row < 0 || row >= BOARD_SIZE) return Optional.empty();
        return Optional.of(squareIn(column, row));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D canvas = (Graphics2D) graphics.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        canvas.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for (int row = 0; row < BOARD_SIZE; row++)
            for (int column = 0; column < BOARD_SIZE; column++)
                paintSquare(canvas, column, row);
        canvas.dispose();
    }

    private void paintSquare(Graphics2D canvas, int column, int row) {
        Square square = squareIn(column, row);
        int x = leftMargin() + column * cellSize();
        int y = topMargin() + row * cellSize();
        canvas.setColor(colorOf(square));
        canvas.fillRect(x, y, cellSize(), cellSize());
        paintCoordinates(canvas, square, column, row, x, y);
        view.board().pieceAt(square).ifPresent(piece -> paintPiece(canvas, piece, x, y));
        if (view.isDestination(square)) paintDestination(canvas, square, x, y);
    }

    private Color colorOf(Square square) {
        if (view.checkedKing().equals(Optional.of(square))) return CHECKED;
        if (view.selectedSquare().equals(Optional.of(square))) return SELECTED;
        if (view.isLastMove(square)) return LAST_MOVE;
        return isLight(square) ? Theme.LIGHT_SQUARE : Theme.DARK_SQUARE;
    }

    private void paintCoordinates(Graphics2D canvas, Square square, int column, int row, int x, int y) {
        canvas.setFont(Theme.font(Font.BOLD, Math.max(10, cellSize() / 6)));
        canvas.setColor(isLight(square) ? Theme.DARK_SQUARE : Theme.LIGHT_SQUARE);
        if (column == 0) canvas.drawString(square.value().substring(1), x + 4, y + canvas.getFontMetrics().getAscent());
        if (row == BOARD_SIZE - 1) {
            String file = square.value().substring(0, 1);
            canvas.drawString(file, x + cellSize() - canvas.getFontMetrics().stringWidth(file) - 4, y + cellSize() - 4);
        }
    }

    private void paintPiece(Graphics2D canvas, Piece piece, int x, int y) {
        Font font = new Font(Font.SERIF, Font.PLAIN, cellSize() * 4 / 5);
        Shape glyph = font.createGlyphVector(canvas.getFontRenderContext(), glyphOf(piece.type())).getOutline();
        Rectangle2D bounds = glyph.getBounds2D();
        Shape centered = AffineTransform.getTranslateInstance(
                x + cellSize() / 2.0 - bounds.getCenterX(),
                y + cellSize() / 2.0 - bounds.getCenterY()
        ).createTransformedShape(glyph);
        canvas.setStroke(new BasicStroke(Math.max(1.5f, cellSize() / 28f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        canvas.setColor(piece.side() == Side.White ? BLACK_PIECE : WHITE_PIECE);
        canvas.draw(centered);
        canvas.setColor(piece.side() == Side.White ? WHITE_PIECE : BLACK_PIECE);
        canvas.fill(centered);
    }

    private void paintDestination(Graphics2D canvas, Square square, int x, int y) {
        canvas.setColor(DESTINATION);
        int margin = view.board().pieceAt(square).isPresent() ? cellSize() / 14 : cellSize() * 3 / 8;
        int size = cellSize() - 2 * margin;
        canvas.setStroke(new BasicStroke(cellSize() / 14f));
        if (view.board().pieceAt(square).isPresent()) canvas.drawOval(x + margin, y + margin, size, size);
        else canvas.fillOval(x + margin, y + margin, size, size);
    }

    private String glyphOf(PieceType type) {
        return switch (type) {
            case King -> "\u265A";
            case Queen -> "\u265B";
            case Rook -> "\u265C";
            case Bishop -> "\u265D";
            case Knight -> "\u265E";
            case Pawn -> "\u265F";
        };
    }

    private boolean isLight(Square square) {
        return (square.file() + square.rank()) % 2 == 1;
    }

    private Square squareIn(int column, int row) {
        return view.bottomSide() == Side.White
                ? new Square(column, BOARD_SIZE - 1 - row)
                : new Square(BOARD_SIZE - 1 - column, row);
    }

    private int cellSize() {
        return Math.max(1, Math.min(getWidth(), getHeight()) / BOARD_SIZE);
    }

    private int leftMargin() {
        return (getWidth() - BOARD_SIZE * cellSize()) / 2;
    }

    private int topMargin() {
        return (getHeight() - BOARD_SIZE * cellSize()) / 2;
    }
}
