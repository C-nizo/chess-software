package software.ulpgc.chess.architecture.operations;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ServiceException;
import software.ulpgc.chess.architecture.model.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.architecture.operations.FakeChessService.*;

class OperationsTest {
    private final FakeChessService service = new FakeChessService();
    private final AccessOperation access = new AccessOperation(service);
    private final RoomOperation rooms = new RoomOperation(service);
    private final GameOperation games = new GameOperation(service);
    private final Session alice = sessionOf("alice");
    private final Session bob = sessionOf("bob");
    private final Session carol = sessionOf("carol");

    @Test
    void registeringAlsoOpensTheSession() {
        Credentials credentials = new Credentials("alice", "fictional-pass");
        assertEquals(alice, access.register(credentials).join());
        assertFailure(Failure.ALIAS_TAKEN, access.register(credentials));
        assertFailure(Failure.INVALID_CREDENTIALS, access.enter(new Credentials("alice", "another-pass")));
    }

    @Test
    void credentialsDoNotShowThePassword() {
        assertFalse(new Credentials("alice", "fictional-pass").toString().contains("fictional-pass"));
    }

    @Test
    void secondPlayerJoinsWithTheTypedCode() {
        assertEquals(Optional.of(Side.White), rooms.create(alice).join().side());
        assertEquals(Optional.of(Side.Black), rooms.enter(bob, " k7m2qx4b ").join().side());
        assertEquals(1, service.joins());
    }

    @Test
    void playersResumeTheirPlaceWithoutJoiningAgain() {
        service.setRoom("alice", "bob");
        assertEquals(Optional.of(Side.White), rooms.enter(alice, CODE.value()).join().side());
        assertEquals(Optional.of(Side.Black), rooms.enter(bob, CODE.value()).join().side());
        assertEquals(0, service.joins());
    }

    @Test
    void creatorResumesAWaitingRoomWithoutTakingBlack() {
        rooms.create(alice).join();
        assertEquals(Optional.of(Side.White), rooms.enter(alice, CODE.value()).join().side());
        assertEquals(0, service.joins());
        assertEquals(Optional.of(Side.Black), rooms.enter(bob, CODE.value()).join().side());
    }

    @Test
    void resumesWhenAnEarlierJoinHadAlreadySucceeded() {
        FakeChessService delayed = new FakeChessService() {
            private boolean isFirst = true;

            @Override
            public CompletableFuture<Room> findRoom(Session session, RoomCode code) {
                if (!isFirst) return super.findRoom(session, code);
                isFirst = false;
                return CompletableFuture.completedFuture(new Room(code, new PlayerId("alice"), Optional.empty()));
            }
        };
        delayed.setRoom("alice", "bob");
        assertEquals(Optional.of(Side.Black), new RoomOperation(delayed).enter(bob, CODE.value()).join().side());
    }

    @Test
    void rejectsThirdPlayersAndWrongCodes() {
        service.setRoom("alice", "bob");
        assertFailure(Failure.ROOM_FULL, rooms.enter(carol, CODE.value()));
        assertFailure(Failure.ROOM_NOT_FOUND, rooms.enter(carol, "ABCDEFGH"));
        assertFailure(Failure.INVALID_CODE, rooms.enter(carol, ""));
        assertFailure(Failure.INVALID_CODE, rooms.watch(carol, "../games"));
    }

    @Test
    void waitsForTheSecondPlayerAndThenStarts() {
        Match match = rooms.create(alice).join();
        assertEquals(Optional.empty(), games.refresh(match).join());
        rooms.enter(bob, CODE.value()).join();
        assertEquals(Optional.of(initialState()), games.refresh(match).join());
        assertEquals(new PlayerNames("alice", "bob"), games.namesIn(initialState()).join());
    }

    @Test
    void resumedMatchContinuesFromTheStoredState() {
        Match match = startedBy(alice);
        games.move(match, seenIn(match), move("e2", "e3")).join();
        Match resumed = rooms.enter(bob, CODE.value()).join();
        assertEquals(1, games.refresh(resumed).join().orElseThrow().version());
        assertTrue(resumed.canMoveFrom(seenIn(resumed), Square.at("e7")));
        assertEquals(List.of(move("e2", "e3")), games.historyOf(resumed).join().moves());
    }

    @Test
    void watchersNeverStartNorMove() {
        service.setRoom("alice", "bob");
        Match watching = rooms.watch(carol, CODE.value()).join();
        assertEquals(Optional.empty(), games.refresh(watching).join());
        games.refresh(rooms.enter(alice, CODE.value()).join()).join();
        assertEquals(Optional.of(initialState()), games.refresh(watching).join());
        assertFalse(watching.canMoveFrom(seenIn(watching), Square.at("e2")));
        assertFalse(watching.canMoveFrom(seenIn(watching), Square.at("e7")));
        assertEquals(0, service.joins());
    }

    @Test
    void watcherSeesOtherFailures() {
        service.setRoom("alice", "bob");
        Match watching = rooms.watch(carol, CODE.value()).join();
        service.failWith(Failure.SERVICE_UNAVAILABLE);
        assertFailure(Failure.SERVICE_UNAVAILABLE, games.refresh(watching));
    }

    @Test
    void playersOnlyMoveTheirPiecesOnTheirTurn() {
        Match match = startedBy(alice);
        assertTrue(match.canMoveFrom(seenIn(match), Square.at("e2")));
        assertFalse(match.canMoveFrom(seenIn(match), Square.at("e7")));
        assertFalse(match.canMoveFrom(seenIn(match), Square.at("e4")));
        games.move(match, seenIn(match), move("e2", "e3")).join();
        assertFalse(match.canMoveFrom(seenIn(match), Square.at("e3")));
    }

    @Test
    void ignoresResponsesOlderThanTheLatestState() {
        Match match = startedBy(alice);
        GameState moved = games.move(match, seenIn(match), move("e2", "e3")).join();
        assertEquals(moved, match.update(initialState()));
        assertEquals(Optional.of(moved), match.latestState());
    }

    @Test
    void rejectsMovesDecidedOnAnOlderPosition() {
        Match match = startedBy(alice);
        GameState seenState = seenIn(match);
        games.move(match, seenState, move("e2", "e3")).join();
        assertFailure(Failure.VERSION_CONFLICT, games.move(match, seenState, move("e3", "e4")));
        assertEquals(List.of(move("e2", "e3")), service.moves());
    }

    @Test
    void finishedGamesCannotContinue() {
        Match match = Match.playing(alice, new Room(CODE, alice.player(), Optional.of(bob.player())));
        GameState state = initialState();
        match.update(new GameState(state.white(), state.black(), 1, Side.White, GameStatus.Checkmate, state.board()));
        assertFalse(match.canMoveFrom(seenIn(match), Square.at("e2")));
    }

    private Match startedBy(Session session) {
        service.setRoom("alice", "bob");
        Match match = rooms.enter(session, CODE.value()).join();
        games.refresh(match).join();
        return match;
    }

    private GameState seenIn(Match match) {
        return match.latestState().orElseThrow();
    }

    private Move move(String from, String to) {
        return new Move(Square.at(from), Square.at(to), Optional.empty());
    }

    private void assertFailure(Failure failure, CompletableFuture<?> result) {
        assertEquals(failure, ServiceException.failureOf(assertThrows(CompletionException.class, result::join)));
    }
}
