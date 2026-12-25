package software.ulpgc.chess.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.model.Password;
import software.ulpgc.chess.architecture.model.PasswordHash;

import static org.junit.jupiter.api.Assertions.*;

class Pbkdf2PasswordHasherTest {
    private final Password password = new Password("fictional-pass");
    private final Pbkdf2PasswordHasher hasher = new Pbkdf2PasswordHasher(1000);

    @Test
    void recognizesOnlyTheOriginalPassword() {
        PasswordHash hash = hasher.hash(password);
        assertTrue(hasher.matches(password, hash));
        assertFalse(hasher.matches(new Password("fictional-Pass"), hash));
    }

    @Test
    void usesADifferentSaltEachTimeAndNeverStoresThePassword() {
        PasswordHash hash = hasher.hash(password);
        assertNotEquals(hash, hasher.hash(password));
        assertFalse(hash.value().contains(password.value()));
    }

    @Test
    void recognizesHashesCreatedWithOtherIterations() {
        assertTrue(new Pbkdf2PasswordHasher(2000).matches(password, hasher.hash(password)));
    }

    @Test
    void matchesAKnownVector() {
        PasswordHash hash = new PasswordHash("4096:c2FsdFNBTFRzYWx0U0FMVHNhbHRTQUxUc2FsdFNBTFRzYWx0:"
                + "NIyJ28vTKy8y2BS4EW6EzysXNH68GAAYHE4qH7jdU+E=");
        assertTrue(hasher.matches(new Password("passwordPASSWORDpassword"), hash));
    }
}
