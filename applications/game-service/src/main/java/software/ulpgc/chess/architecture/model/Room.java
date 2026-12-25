package software.ulpgc.chess.architecture.model;

import java.util.Optional;

public record Room(PlayerId white, Optional<PlayerId> black) {
    public Optional<Participants> participants() {
        return black.map(player -> new Participants(white, player));
    }
}
