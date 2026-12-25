package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ports.in.Operation.Input;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.ports.out.PlayersService;

public class Authentication {
    private final PlayersService players;

    public Authentication(PlayersService players) {
        this.players = players;
    }

    public PlayerId playerIn(Input input) {
        return input.get("token")
                .flatMap(players::playerWith)
                .orElseThrow(() -> new OperationException(Failure.INVALID_SESSION));
    }
}
