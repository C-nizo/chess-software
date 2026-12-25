package software.ulpgc.chess.architecture.model;

public record PlayerNames(String white, String black) {
    public String of(Side side) {
        return side == Side.White ? white : black;
    }
}
