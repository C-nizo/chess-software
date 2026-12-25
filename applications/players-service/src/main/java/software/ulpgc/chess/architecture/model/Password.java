package software.ulpgc.chess.architecture.model;

public record Password(String value) {
    public Password {
        if (value.length() < 8 || value.length() > 128) throw new IllegalArgumentException("Invalid password length");
    }

    @Override
    public String toString() {
        return "Password[hidden]";
    }
}
