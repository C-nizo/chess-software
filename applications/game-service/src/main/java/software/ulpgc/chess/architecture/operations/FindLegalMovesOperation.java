package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.domain.LegalMoves;
import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.model.board.Square;
import software.ulpgc.chess.architecture.ports.out.LegalMovesSerializer;

public class FindLegalMovesOperation implements Operation {
    private final Authentication authentication;
    private final StoredGames games;
    private final LegalMovesSerializer serializer;

    public FindLegalMovesOperation(Authentication authentication, StoredGames games, LegalMovesSerializer serializer) {
        this.authentication = authentication;
        this.games = games;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        authentication.playerIn(input);
        Square from = squareIn(input);
        Game game = games.require(new GameId(input.require("id")));
        return Output.ok(serializer.serialize(game, new LegalMoves(game.position()).from(from)));
    }

    private Square squareIn(Input input) {
        try {
            return Square.at(input.require("from"));
        } catch (IllegalArgumentException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }
}
