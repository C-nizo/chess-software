package software.ulpgc.chess.architecture.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoomTest {
    private final PlayerId alice = new PlayerId("alice");
    private final PlayerId bob = new PlayerId("bob");

    @Test
    void creatorWaitsWithWhite() {
        Room room = Room.createdBy(alice);
        assertEquals(alice, room.white());
        assertFalse(room.isReady());
        assertTrue(room.has(alice));
        assertFalse(room.has(bob));
    }

    @Test
    void secondPlayerTakesBlackWithoutChangingTheOriginalRoom() {
        Room waiting = Room.createdBy(alice);
        Room ready = waiting.joinedBy(bob);
        assertTrue(ready.isReady());
        assertTrue(ready.has(bob));
        assertEquals(waiting.id(), ready.id());
        assertFalse(waiting.isReady());
    }

    @Test
    void onePlayerCannotTakeBothPlaces() {
        assertThrows(IllegalArgumentException.class, () -> Room.createdBy(alice).joinedBy(alice));
    }

    @Test
    void codesAreEasyToShare() {
        assertTrue(RoomId.random().value().matches("[A-HJ-NP-Z2-9]{8}"));
        assertNotEquals(RoomId.random(), RoomId.random());
    }
}
