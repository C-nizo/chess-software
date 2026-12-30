package software.ulpgc.chess.architecture.model;

import java.util.Locale;

public record RoomCode(String value) {
    public RoomCode {
        if (!value.matches("[A-HJ-NP-Z2-9]{8}")) throw new IllegalArgumentException("Invalid room code");
    }

    public static RoomCode typedAs(String text) {
        return new RoomCode(text.strip().toUpperCase(Locale.ROOT));
    }
}
