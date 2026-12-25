package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.CastlingRight;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.State;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Rank;
import software.ulpgc.chess.architecture.model.board.Square;
import software.ulpgc.chess.architecture.ports.out.PositionDeserializer;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class FenDeserializer implements PositionDeserializer {
    private final FenBoardDeserializer boardDeserializer = new FenBoardDeserializer();

    @Override
    public Position deserialize(String value) {
        String[] fields = value.split(" ", -1);
        check(fields.length == 6, "six fields are required");
        Position position = new Position(boardDeserializer.deserialize(fields[0]), stateIn(fields));
        check(hasCoherentCastlingRights(position), "castling rights do not match the board");
        check(hasCoherentEnPassantTarget(position), "en passant target does not match the board");
        return position;
    }

    private State stateIn(String[] fields) {
        return new State(
                sideIn(fields[1]),
                castlingRightsIn(fields[2]),
                enPassantTargetIn(fields[3]),
                numberIn(fields[4], 0),
                numberIn(fields[5], 1)
        );
    }

    private Color sideIn(String field) {
        check(field.matches("[wb]"), "side must be w or b");
        return field.equals("w") ? Color.White : Color.Black;
    }

    private Set<CastlingRight> castlingRightsIn(String field) {
        check(field.matches("-|(?=.)K?Q?k?q?"), "unknown castling rights");
        return Arrays.stream(CastlingRight.values())
                .filter(right -> field.indexOf(right.symbol()) >= 0)
                .collect(Collectors.toSet());
    }

    private Optional<Square> enPassantTargetIn(String field) {
        return field.equals("-") ? Optional.empty() : Optional.of(Square.at(field));
    }

    private int numberIn(String field, int minimum) {
        check(field.matches("[0-9]{1,6}"), "counters must be numbers");
        int number = Integer.parseInt(field);
        check(number >= minimum, "counter below its minimum");
        return number;
    }

    private boolean hasCoherentCastlingRights(Position position) {
        return position.state().castlingRights().stream()
                .allMatch(right -> isCoherent(right, position.board()));
    }

    private boolean isCoherent(CastlingRight right, Board board) {
        return board.holds(right.kingSquare(), piece -> piece == Piece.kingOf(right.color()))
                && board.holds(right.rookSquare(), piece -> piece == Piece.of(right.color(), 'r'));
    }

    private boolean hasCoherentEnPassantTarget(Position position) {
        return position.state().enPassantTarget()
                .map(target -> isCoherent(target, position))
                .orElse(true);
    }

    private boolean isCoherent(Square target, Position position) {
        Color opponent = position.state().side().opposite();
        if (target.rank() != (opponent == Color.White ? Rank.Three : Rank.Six)) return false;
        Square origin = Square.at(target.fileIndex(), target.rankIndex() - opponent.direction());
        Square pawn = Square.at(target.fileIndex(), target.rankIndex() + opponent.direction());
        return position.board().pieceAt(target).isEmpty()
                && position.board().pieceAt(origin).isEmpty()
                && position.board().holds(pawn, piece -> piece == Piece.of(opponent, 'p'));
    }

    private void check(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException("Invalid FEN: " + message);
    }
}
