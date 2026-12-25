package software.ulpgc.chess.architecture.model;

import java.util.UUID;

public record PlayerId(String value) {
    public static PlayerId random() {
        return new PlayerId(UUID.randomUUID().toString());
    }
}
