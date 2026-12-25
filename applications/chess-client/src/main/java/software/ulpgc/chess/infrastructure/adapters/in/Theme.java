package software.ulpgc.chess.infrastructure.adapters.in;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.Border;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

class Theme {
    static final Color BACKGROUND = new Color(0xF3F1EC);
    static final Color SURFACE = Color.WHITE;
    static final Color TEXT = new Color(0x26282B);
    static final Color MUTED = new Color(0x5F6368);
    static final Color LINE = new Color(0xD5D1C8);
    static final Color ACCENT = new Color(0x2F6B4F);
    static final Color ERROR = new Color(0xB3261E);
    static final Color LIGHT_SQUARE = new Color(0xEBE3D0);
    static final Color DARK_SQUARE = new Color(0x9A7B5B);

    private Theme() {
    }

    static Font font(int style, int size) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    static <T extends JTextField> T field(T field, String name) {
        field.setName(name);
        field.setFont(font(Font.PLAIN, 16));
        field.setForeground(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(line(), BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        return field;
    }

    static JPanel transparent(JPanel panel) {
        panel.setOpaque(false);
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    static JPanel card(JPanel panel) {
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(line(), BorderFactory.createEmptyBorder(24, 28, 24, 28)));
        return panel;
    }

    private static Border line() {
        return BorderFactory.createLineBorder(LINE);
    }
}
