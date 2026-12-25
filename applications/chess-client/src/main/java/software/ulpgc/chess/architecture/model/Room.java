package software.ulpgc.chess.architecture.model;

import java.util.Optional;

public record Room(RoomCode code, PlayerId white, Optional<PlayerId> black) {
    public boolean isReady() {
        return black.isPresent();
    }

    public Optional<Side> sideOf(PlayerId player) {
        if (player.equals(white)) return Optional.of(Side.White);
        return black.filter(player::equals).map(present -> Side.Black);
    }
}
