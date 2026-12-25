package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.board.Color;

import java.util.Optional;

public record Participants(PlayerId white, PlayerId black) {
    public Participants {
        if (white.equals(black)) throw new IllegalArgumentException("A player cannot play against themselves");
    }

    public Optional<Color> colorOf(PlayerId player) {
        if (player.equals(white)) return Optional.of(Color.White);
        if (player.equals(black)) return Optional.of(Color.Black);
        return Optional.empty();
    }
}
