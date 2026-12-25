package software.ulpgc.chess.architecture;

import java.util.Arrays;

public enum Failure {
    INVALID_REQUEST,
    INVALID_CREDENTIALS,
    INVALID_SESSION,
    INVALID_CODE,
    ALIAS_TAKEN,
    ROOM_NOT_FOUND,
    ROOM_NOT_READY,
    ROOM_FULL,
    ALREADY_IN_ROOM,
    GAME_NOT_FOUND,
    GAME_FINISHED,
    NOT_A_PARTICIPANT,
    NOT_YOUR_TURN,
    ILLEGAL_MOVE,
    VERSION_CONFLICT,
    SERVICE_UNAVAILABLE,
    CONNECTION_FAILED,
    UNEXPECTED;

    public static Failure of(String name) {
        return Arrays.stream(values())
                .filter(failure -> failure.name().equals(name))
                .findFirst()
                .orElse(UNEXPECTED);
    }
}
