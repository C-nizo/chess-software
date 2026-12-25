package software.ulpgc.chess.architecture.ports;

import software.ulpgc.chess.architecture.model.Game;
import software.ulpgc.chess.architecture.model.Move;

import java.util.List;

public interface LegalMovesSerializer {
    String serialize(Game game, List<Move> moves);
}
