package software.ulpgc.chess.infrastructure.adapters.in;

import com.google.gson.Gson;
import io.javalin.http.Context;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;

import java.util.Map;

public class FailureEndPoint {
    private static final System.Logger LOGGER = System.getLogger(FailureEndPoint.class.getName());
    private final Gson gson = new Gson();

    public void handle(OperationException exception, Context context) {
        respond(context, statusOf(exception.failure()), exception.failure().name());
    }

    public void handleUnexpected(Exception exception, Context context) {
        LOGGER.log(System.Logger.Level.ERROR, "Unexpected failure", exception);
        respond(context, 500, "INTERNAL_ERROR");
    }

    private void respond(Context context, int status, String error) {
        context.status(status)
                .contentType("application/json")
                .result(gson.toJson(Map.of("error", error)));
    }

    private int statusOf(Failure failure) {
        return switch (failure) {
            case INVALID_REQUEST -> 400;
            case INVALID_SESSION -> 401;
            case NOT_A_PARTICIPANT -> 403;
            case GAME_NOT_FOUND, ROOM_NOT_FOUND -> 404;
            case ROOM_NOT_READY, VERSION_CONFLICT, GAME_FINISHED, NOT_YOUR_TURN, ILLEGAL_MOVE -> 409;
            case SERVICE_UNAVAILABLE -> 503;
        };
    }
}
