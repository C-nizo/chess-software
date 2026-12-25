package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.model.GameStatus;
import software.ulpgc.chess.architecture.model.Position;

public class StatusCalculator {
    public GameStatus calculate(Position position) {
        boolean isInCheck = new ThreatDetector(position).isInCheck(position.state().side());
        if (new LegalMoves(position).isEmpty()) return isInCheck ? GameStatus.Checkmate : GameStatus.Stalemate;
        return isInCheck ? GameStatus.Check : GameStatus.Active;
    }
}
