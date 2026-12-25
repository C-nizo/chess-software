package software.ulpgc.chess.architecture.domain;

import software.ulpgc.chess.architecture.model.GameStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static software.ulpgc.chess.ChessNotation.position;

class StatusCalculatorTest {

    @ParameterizedTest
    @CsvSource({
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1, Active, false",
            "4k3/8/8/8/4r3/8/8/4K3 w - - 0 1, Check, false",
            "rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3, Checkmate, true",
            "7k/5Q2/6K1/8/8/8/8/8 b - - 0 1, Stalemate, true"
    })
    void calculatesTheStatusOfTheSideToMove(String fen, GameStatus expected, boolean finished) {
        GameStatus status = new StatusCalculator().calculate(position(fen));
        assertEquals(expected, status);
        assertEquals(finished, status.isFinished());
    }
}
