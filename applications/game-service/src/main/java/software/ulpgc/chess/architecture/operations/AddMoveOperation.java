package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.domain.StatusCalculator;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.MoveException;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.ports.out.GameSerializer;

public class AddMoveOperation implements Operation {
    private final Authentication authentication;
    private final StoredGames games;
    private final GameSerializer serializer;

    public AddMoveOperation(Authentication authentication, StoredGames games, GameSerializer serializer) {
        this.authentication = authentication;
        this.games = games;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        PlayerId player = authentication.playerIn(input);
        MoveRequest request = MoveRequest.from(input);
        Game game = games.require(new GameId(input.require("id")));
        checkCanMove(game, colorOf(player, game), request.expectedVersion());
        add(request.move(), game);
        return Output.ok(serializer.serialize(game));
    }

    private Color colorOf(PlayerId player, Game game) {
        return game.participants().colorOf(player)
                .orElseThrow(() -> new OperationException(Failure.NOT_A_PARTICIPANT));
    }

    private void checkCanMove(Game game, Color color, int expectedVersion) {
        if (game.version() != expectedVersion) throw new OperationException(Failure.VERSION_CONFLICT);
        if (new StatusCalculator().calculate(game.position()).isFinished()) throw new OperationException(Failure.GAME_FINISHED);
        if (game.position().state().side() != color) throw new OperationException(Failure.NOT_YOUR_TURN);
    }

    private void add(Move move, Game game) {
        try {
            game.add(move);
        } catch (MoveException e) {
            throw new OperationException(Failure.ILLEGAL_MOVE);
        }
        if (!games.save(game)) throw new OperationException(Failure.VERSION_CONFLICT);
    }
}
