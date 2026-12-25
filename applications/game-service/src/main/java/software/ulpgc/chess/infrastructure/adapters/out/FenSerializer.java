package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.Board;
import software.ulpgc.chess.architecture.model.CastlingRight;
import software.ulpgc.chess.architecture.model.Position;
import software.ulpgc.chess.architecture.model.State;
import software.ulpgc.chess.architecture.model.board.Color;
import software.ulpgc.chess.architecture.model.board.File;
import software.ulpgc.chess.architecture.model.board.Piece;
import software.ulpgc.chess.architecture.model.board.Rank;
import software.ulpgc.chess.architecture.model.board.Square;
import software.ulpgc.chess.architecture.ports.out.PositionSerializer;

import java.util.Arrays;
import java.util.Comparator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class FenSerializer implements PositionSerializer {
    private static final Pattern EMPTY_SQUARES = Pattern.compile("1+");

    @Override
    public String serialize(Position position) {
        State state = position.state();
        return String.join(" ",
                serialize(position.board()),
                state.side() == Color.White ? "w" : "b",
                castlingRightsOf(state),
                state.enPassantTarget().map(Square::value).orElse("-"),
                String.valueOf(state.halfmoveClock()),
                String.valueOf(state.fullmoveNumber())
        );
    }

    private String serialize(Board board) {
        return Arrays.stream(Rank.values())
                .sorted(Comparator.reverseOrder())
                .map(rank -> serialize(board, rank))
                .collect(Collectors.joining("/"));
    }

    private String serialize(Board board, Rank rank) {
        String symbols = Arrays.stream(File.values())
                .map(file -> board.pieceAt(Square.at(file, rank)))
                .map(piece -> piece.map(Piece::symbol).orElse('1'))
                .map(String::valueOf)
                .collect(Collectors.joining());
        return EMPTY_SQUARES.matcher(symbols)
                .replaceAll(match -> String.valueOf(match.group().length()));
    }

    private String castlingRightsOf(State state) {
        String symbols = Arrays.stream(CastlingRight.values())
                .filter(state::has)
                .map(CastlingRight::symbol)
                .map(String::valueOf)
                .collect(Collectors.joining());
        return symbols.isEmpty() ? "-" : symbols;
    }
}
