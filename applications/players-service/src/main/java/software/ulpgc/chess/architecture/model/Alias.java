package software.ulpgc.chess.architecture.model;

public record Alias(String value) {
    public Alias {
        if (!value.matches("[A-Za-z0-9_-]{3,20}")) throw new IllegalArgumentException("Invalid alias");
    }
}
