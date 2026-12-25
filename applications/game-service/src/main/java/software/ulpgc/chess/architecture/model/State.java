package software.ulpgc.chess.architecture.model;

import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Square;

import java.util.Optional;
import java.util.Set;

public record State(
        Color side,
        Set<CastlingRight> castlingRights,
        Optional<Square> enPassantTarget,
        int halfmoveClock,
        int fullmoveNumber
) {
    public State {
        castlingRights = Set.copyOf(castlingRights);
    }

    public static State starting() {
        return new State(Color.White, CastlingRight.all(), Optional.empty(), 0, 1);
    }

    public boolean has(CastlingRight right) {
        return castlingRights.contains(right);
    }
}
