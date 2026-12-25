package software.ulpgc.chess.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import software.ulpgc.chess.architecture.model.Position;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.ChessNotation.STARTING;

class FenTest {
    private final FenSerializer serializer = new FenSerializer();
    private final FenDeserializer deserializer = new FenDeserializer();

    @Test
    void representsTheStartingPosition() {
        assertEquals(STARTING, serializer.serialize(Position.starting()));
        assertEquals(Position.starting(), deserializer.deserialize(STARTING));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "4k3/8/8/8/8/8/8/4K3 b - - 12 40",
            "r3k2r/8/8/8/8/8/8/R3K2R w Kq - 3 20",
            "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
            "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq c6 0 2"
    })
    void survivesARoundTrip(String fen) {
        assertEquals(fen, serializer.serialize(deserializer.deserialize(fen)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "4k3/8/8/8/8/8/8/4K3",
            "4k3/8/8/8/8/8/8/4K3 w - - 0",
            "4k3/8/8/8/8/8/4K3 w - - 0 1",
            "4k3/9/8/8/8/8/8/4K3 w - - 0 1",
            "4k3/7/8/8/8/8/8/4K3 w - - 0 1",
            "4k3/7x/8/8/8/8/8/4K3 w - - 0 1",
            "8/8/8/8/8/8/8/4K3 w - - 0 1",
            "4k3/8/8/8/8/8/8/3KK3 w - - 0 1",
            "P3k3/8/8/8/8/8/8/4K3 w - - 0 1",
            "4k3/8/8/8/8/8/8/4K3 x - - 0 1",
            "4k3/8/8/8/8/8/8/4K3 w qK - 0 1",
            "4k3/8/8/8/8/8/8/4K3 w  - 0 1",
            "4k3/8/8/8/8/8/8/4K3 w K - 0 1",
            "4k3/8/8/8/8/8/8/4K3 w - e9 0 1",
            "4k3/8/8/8/8/8/8/4K3 w - e6 0 1",
            "4k3/8/8/8/4P3/8/8/4K3 w - e3 0 1",
            "4k3/8/8/8/8/8/8/4K3 w - - -1 1",
            "4k3/8/8/8/8/8/8/4K3 w - - 0 0"
    })
    void rejectsIncompleteOrIncoherentValues(String fen) {
        assertThrows(IllegalArgumentException.class, () -> deserializer.deserialize(fen));
    }
}
