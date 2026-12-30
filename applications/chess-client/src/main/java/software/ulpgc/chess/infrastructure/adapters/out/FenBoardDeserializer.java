package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.Piece;
import software.ulpgc.chess.architecture.model.PieceType;
import software.ulpgc.chess.architecture.model.Side;
import software.ulpgc.chess.architecture.model.Square;

import java.util.HashMap;
import java.util.Map;

class FenBoardDeserializer {
    Board deserialize(String fen) {
        Map<Square, Piece> pieces = new HashMap<>();
        String[] ranks = fen.split(" ")[0].split("/");
        for (int i = 0; i < ranks.length; i++) addRank(ranks[i], Square.BOARD_SIZE - 1 - i, pieces);
        return new Board(pieces);
    }

    private void addRank(String symbols, int rank, Map<Square, Piece> pieces) {
        int file = 0;
        for (char symbol : symbols.toCharArray()) {
            if (Character.isDigit(symbol)) file += Character.getNumericValue(symbol);
            else pieces.put(new Square(file++, rank), pieceOf(symbol));
        }
    }

    private Piece pieceOf(char symbol) {
        Side side = Character.isUpperCase(symbol) ? Side.White : Side.Black;
        return new Piece(side, PieceType.of(Character.toLowerCase(symbol)));
    }
}
