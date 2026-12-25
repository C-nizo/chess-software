package software.ulpgc.chess.architecture.model;

import java.security.SecureRandom;
import java.util.stream.Collectors;

public record RoomId(String value) {
    private static final String SYMBOLS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LENGTH = 8;

    public static RoomId random() {
        return new RoomId(new SecureRandom().ints(LENGTH, 0, SYMBOLS.length())
                .mapToObj(SYMBOLS::charAt)
                .map(String::valueOf)
                .collect(Collectors.joining()));
    }
}
