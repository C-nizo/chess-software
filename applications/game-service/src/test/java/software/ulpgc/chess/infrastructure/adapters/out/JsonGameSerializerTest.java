package software.ulpgc.chess.infrastructure.adapters.out;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.domain.GameFactory;
import software.ulpgc.chess.architecture.model.*;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.ChessNotation.*;

class JsonGameSerializerTest {
    private final GameFactory factory = new GameFactory();
    private final JsonGameSerializer serializer = new JsonGameSerializer(new FenSerializer());
    private final JsonGameDeserializer deserializer = new JsonGameDeserializer(new FenDeserializer(), factory);
    private final Participants participants = new Participants(new PlayerId("white"), new PlayerId("black"));
    private final Instant createdAt = Instant.parse("2026-12-25T10:00:00.123456Z");

    @Test
    void restoresTheSameGame() {
        Position initial = position("4k3/P7/8/8/8/8/8/4K3 w - - 0 1");
        Game game = factory.restore(new GameId("room"), participants, createdAt, initial, List.of(move("a7a8n"), move("e8e7")));
        Game restored = deserializer.deserialize(serializer.serialize(game));
        assertEquals(game.id(), restored.id());
        assertEquals(participants, restored.participants());
        assertEquals(createdAt, restored.createdAt());
        assertEquals(initial, restored.initialPosition());
        assertEquals(game.moves(), restored.moves());
        assertEquals(game.position(), restored.position());
    }

    @Test
    void createdGameRejectsIllegalMoves() {
        Game game = factory.create(new GameId("room"), participants, createdAt);
        assertThrows(MoveException.class, () -> game.add(move("e2e5")));
    }

    @Test
    void restoredGameRejectsIllegalMoves() {
        Game created = factory.create(new GameId("room"), participants, createdAt).add(move("e2e4"));
        Game restored = deserializer.deserialize(serializer.serialize(created));
        assertThrows(MoveException.class, () -> restored.add(move("e4e5")));
        assertEquals(1, restored.version());
    }

    @Test
    void storedGameWithIllegalMovesIsNotRestored() {
        String stored = serializer.serialize(factory.create(new GameId("room"), participants, createdAt))
                .replace("\"moves\":[]", "\"moves\":[\"e2e5\"]");
        assertThrows(MoveException.class, () -> deserializer.deserialize(stored));
    }
}
