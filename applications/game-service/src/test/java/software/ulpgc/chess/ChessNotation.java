package software.ulpgc.chess;

import software.ulpgc.chess.architecture.model.Move;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.Promotion;
import software.ulpgc.chess.architecture.model.board.Square;
import software.ulpgc.chess.infrastructure.adapters.out.FenDeserializer;
import software.ulpgc.chess.infrastructure.adapters.out.FenSerializer;

public class ChessNotation {
    public static final String STARTING = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    public static Position position(String fen) {
        return new FenDeserializer().deserialize(fen);
    }

    public static String fen(Position position) {
        return new FenSerializer().serialize(position);
    }

    public static Move move(String value) {
        Move move = new Move(Square.at(value.substring(0, 2)), Square.at(value.substring(2, 4)));
        return value.length() == 4 ? move : move.promotingTo(Promotion.of(value.charAt(4)));
    }
}
