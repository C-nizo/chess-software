package software.ulpgc.chess.infrastructure.adapters.in;

import software.ulpgc.chess.architecture.model.GameState;
import software.ulpgc.chess.architecture.model.Match;
import software.ulpgc.chess.architecture.model.PlayerNames;
import software.ulpgc.chess.architecture.model.Side;

import java.util.Optional;

class StatusText {
    private StatusText() {
    }

    static String waiting(Match match) {
        return match.isWatching()
                ? "La partida todavía no ha empezado."
                : "Esperando al segundo jugador. Comparte el código de la sala.";
    }

    static String of(Match match, GameState state, PlayerNames names) {
        return switch (state.status()) {
            case Active -> turn(match, state, names);
            case Check -> "¡Jaque! " + turn(match, state, names);
            case Checkmate -> checkmate(match, state.turn().opposite(), names);
            case Stalemate -> "Tablas: rey ahogado.";
        };
    }

    private static String turn(Match match, GameState state, PlayerNames names) {
        return match.side().equals(Optional.of(state.turn())) ? "Es tu turno." : "Turno de " + names.of(state.turn()) + ".";
    }

    private static String checkmate(Match match, Side winner, PlayerNames names) {
        return match.side().equals(Optional.of(winner)) ? "Jaque mate. ¡Has ganado!" : "Jaque mate. Gana " + names.of(winner) + ".";
    }
}
