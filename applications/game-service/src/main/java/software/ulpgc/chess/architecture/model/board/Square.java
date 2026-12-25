package software.ulpgc.chess.architecture.model.board;

import java.util.Arrays;
import java.util.stream.Stream;

public record Square(File file, Rank rank) {

    public static Square at(String value) {
        if (value.length() != 2) throw new IllegalArgumentException("Unknown square: " + value);
        return at(File.of(value.charAt(0)), Rank.of(value.charAt(1)));
    }

    public static Square at(File file, Rank rank) {
        return new Square(file, rank);
    }

    public static Square at(int file, int rank) {
        return at(File.values()[file], Rank.values()[rank]);
    }

    public static Stream<Square> all() {
        return Arrays.stream(Rank.values())
                .flatMap(rank -> Arrays.stream(File.values()).map(file -> at(file, rank)));
    }

    public String value() {
        return "" + file.symbol() + rank.symbol();
    }

    public int fileIndex() {
        return file.ordinal();
    }

    public int rankIndex() {
        return rank.ordinal();
    }

    public boolean isLastRank() {
        return rank == Rank.One || rank == Rank.Eight;
    }

    public Square towards(Square to) {
        int fileStep = Integer.compare(to.fileIndex(), fileIndex());
        int rankStep = Integer.compare(to.rankIndex(), rankIndex());
        return at(fileIndex() + fileStep, rankIndex() + rankStep);
    }
}
