package software.ulpgc.chess.infrastructure.adapters.in;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.javalin.http.Context;
import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.OperationException;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class JavalinContextInput implements Operation.Input {
    private static final String BEARER = "Bearer ";
    private final Map<String, String> values = new HashMap<>();

    public JavalinContextInput(Context context) {
        addBody(context.body());
        context.queryParamMap().forEach((key, parameters) -> values.put(key, parameters.getFirst()));
        values.putAll(context.pathParamMap());
        values.remove("token");
        addToken(context.header("Authorization"));
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(values.get(key));
    }

    private void addBody(String body) {
        if (body.isBlank()) return;
        try {
            JsonParser.parseString(body).getAsJsonObject().asMap().forEach(this::addField);
        } catch (JsonParseException | IllegalStateException e) {
            throw new OperationException(Failure.INVALID_REQUEST);
        }
    }

    private void addField(String name, JsonElement value) {
        if (value.isJsonNull()) return;
        if (!value.isJsonPrimitive()) throw new OperationException(Failure.INVALID_REQUEST);
        values.put(name, value.getAsString());
    }

    private void addToken(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER)) return;
        values.put("token", authorization.substring(BEARER.length()));
    }
}
