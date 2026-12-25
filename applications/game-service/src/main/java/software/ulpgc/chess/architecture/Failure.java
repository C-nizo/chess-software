package software.ulpgc.chess.architecture;

public enum Failure {
    INVALID_REQUEST,
    INVALID_SESSION,
    NOT_A_PARTICIPANT,
    GAME_NOT_FOUND,
    ROOM_NOT_FOUND,
    ROOM_NOT_READY,
    VERSION_CONFLICT,
    GAME_FINISHED,
    NOT_YOUR_TURN,
    ILLEGAL_MOVE,
    SERVICE_UNAVAILABLE
}
