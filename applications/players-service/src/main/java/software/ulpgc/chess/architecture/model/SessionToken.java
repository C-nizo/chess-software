package software.ulpgc.chess.architecture.model;

import java.security.SecureRandom;
import java.util.Base64;

public record SessionToken(String value) {
    private static final int LENGTH = 32;

    public static SessionToken random() {
        byte[] bytes = new byte[LENGTH];
        new SecureRandom().nextBytes(bytes);
        return new SessionToken(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
    }
}
