package software.ulpgc.chess.architecture.model;

import java.util.UUID;

public record UserId(String value) {
    public static UserId random() {
        return new UserId(UUID.randomUUID().toString());
    }
}
