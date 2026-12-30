package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.domain.GameFactory;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.model.Participants;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.ports.out.GameSerializer;
import software.ulpgc.chess.architecture.ports.out.MatchesService;

import java.time.Clock;
import java.util.Optional;

public class CreateGameOperation implements Operation {
    private final Authentication authentication;
    private final MatchesService matches;
    private final StoredGames games;
    private final GameFactory factory;
    private final GameSerializer serializer;
    private final Clock clock;

    public CreateGameOperation(Authentication authentication, MatchesService matches, StoredGames games,
                               GameFactory factory, GameSerializer serializer, Clock clock) {
        this.authentication = authentication;
        this.matches = matches;
        this.games = games;
        this.factory = factory;
        this.serializer = serializer;
        this.clock = clock;
    }

    @Override
    public Output execute(Input input) {
        PlayerId player = authentication.playerIn(input);
        GameId id = new GameId(input.require("id"));
        Optional<Game> existing = games.find(id);
        Participants participants = existing.map(Game::participants)
                .orElseGet(() -> participantsIn(roomOf(id, input)));
        if (participants.colorOf(player).isEmpty()) throw new OperationException(Failure.NOT_A_PARTICIPANT);
        return existing.map(this::found).orElseGet(() -> create(id, participants));
    }

    private Room roomOf(GameId id, Input input) {
        return matches.roomOf(id, input.require("token"))
                .orElseThrow(() -> new OperationException(Failure.ROOM_NOT_FOUND));
    }

    private Participants participantsIn(Room room) {
        return room.participants().orElseThrow(() -> new OperationException(Failure.ROOM_NOT_READY));
    }

    private Output create(GameId id, Participants participants) {
        Game game = factory.create(id, participants, clock.instant());
        return games.save(game) ? Output.created(serializer.serialize(game)) : found(games.require(id));
    }

    private Output found(Game game) {
        return Output.ok(serializer.serialize(game));
    }
}
