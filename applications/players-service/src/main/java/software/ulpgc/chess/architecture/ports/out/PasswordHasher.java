package software.ulpgc.chess.architecture.ports.out;

import software.ulpgc.chess.architecture.model.Password;
import software.ulpgc.chess.architecture.model.PasswordHash;

public interface PasswordHasher {
    PasswordHash hash(Password password);
    boolean matches(Password password, PasswordHash hash);
}
