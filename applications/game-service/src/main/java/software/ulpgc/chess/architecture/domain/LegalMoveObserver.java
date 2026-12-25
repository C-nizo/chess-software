package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.MoveException;
import software.ulpgc.chess.architecture.model.Observer;
import software.ulpgc.chess.architecture.model.Position;

public class LegalMoveObserver implements Observer {
    @Override
    public void check(Position position, Move move) throws MoveException {
        new MoveValidator(position).check(move);
    }
}
