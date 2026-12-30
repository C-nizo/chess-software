package software.ulpgc.chess.architecture.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class RoomCodeTest {
    @ParameterizedTest
    @ValueSource(strings = {"ABCDEFGH", "JKLMNPQR", "STUVWXYZ", "23456789"})
    void acceptsEverySymbolUsedByTheRooms(String value) {
        assertEquals(value, new RoomCode(value).value());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "K7M2QX4", "K7M2QX4BC", "K7M2QX40", "K7M2QX41", "K7M2QX4O", "K7M2QX4I", "K7M2-X4B", "k7m2qx4b"})
    void rejectsOtherFormats(String value) {
        assertThrows(IllegalArgumentException.class, () -> new RoomCode(value));
    }

    @Test
    void normalizesTheTypedText() {
        assertEquals(new RoomCode("K7M2QX4B"), RoomCode.typedAs(" k7m2qx4b "));
    }
}
