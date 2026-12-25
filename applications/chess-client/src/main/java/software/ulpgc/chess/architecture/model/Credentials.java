package software.ulpgc.chess.architecture.model;

public record Credentials(String alias, String password) {
    @Override
    public String toString() {
        return "Credentials[" + alias + "]";
    }
}
