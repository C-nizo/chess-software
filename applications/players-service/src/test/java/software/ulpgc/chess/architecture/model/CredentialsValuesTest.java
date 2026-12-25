package software.ulpgc.chess.architecture.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class CredentialsValuesTest {

    @ParameterizedTest
    @ValueSource(strings = {"", "ab", "abcdefghijklmnopqrstu", "with space", "señal", "a;b;c"})
    void rejectsInvalidAliases(String value) {
        assertThrows(IllegalArgumentException.class, () -> new Alias(value));
    }

    @Test
    void limitsThePasswordLength() {
        assertThrows(IllegalArgumentException.class, () -> new Password("a".repeat(7)));
        assertThrows(IllegalArgumentException.class, () -> new Password("a".repeat(129)));
        assertDoesNotThrow(() -> new Password("a".repeat(8)));
        assertDoesNotThrow(() -> new Password("a".repeat(128)));
    }

    @Test
    void passwordIsNotPrinted() {
        assertFalse(new Password("fictional-pass").toString().contains("fictional"));
    }

    @Test
    void sessionTokensAreNotRepeated() {
        assertNotEquals(SessionToken.random(), SessionToken.random());
    }
}
