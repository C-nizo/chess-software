package software.ulpgc.chess.architecture.model;

import java.util.Optional;

public record Room(RoomId id, PlayerId white, Optional<PlayerId> black) {
    public Room {
        if (black.filter(white::equals).isPresent())
            throw new IllegalArgumentException("A player cannot take both places");
    }

    public static Room createdBy(PlayerId player) {
        return new Room(RoomId.random(), player, Optional.empty());
    }

    public Room joinedBy(PlayerId player) {
        return new Room(id, white, Optional.of(player));
    }

    public boolean isReady() {
        return black.isPresent();
    }

    public boolean has(PlayerId player) {
        return white.equals(player) || black.filter(player::equals).isPresent();
    }
}
