package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.PieceType;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.util.List;
import java.util.Optional;

class PromotionDialog implements PromotionChooser {
    private final Component parent;

    PromotionDialog(Component parent) {
        this.parent = parent;
    }

    @Override
    public Optional<PieceType> choose(List<PieceType> options) {
        Object[] names = options.stream().map(this::nameOf).toArray();
        int chosen = JOptionPane.showOptionDialog(parent, "Elige la pieza en la que se convierte el peón.", "Coronación",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, names, names[0]);
        return chosen < 0 ? Optional.empty() : Optional.of(options.get(chosen));
    }

    private String nameOf(PieceType type) {
        return switch (type) {
            case Queen -> "Dama";
            case Rook -> "Torre";
            case Bishop -> "Alfil";
            case Knight -> "Caballo";
            case King -> "Rey";
            case Pawn -> "Peón";
        };
    }
}
