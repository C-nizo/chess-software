package software.ulpgc.chess.infrastructure.adapters.in;

import io.javalin.http.Context;
import software.ulpgc.chess.architecture.ports.in.Operation;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class JavalinContextInput implements Operation.Input {
    private static final String BEARER = "Bearer ";
    private final Map<String, String> values;

    public JavalinContextInput(Context context) {
        this.values = new HashMap<>(context.pathParamMap());
        addToken(context.header("Authorization"));
    }

    @Override
    public Optional<String> get(String key) {
        return Optional.ofNullable(values.get(key));
    }

    private void addToken(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER)) return;
        values.put("token", authorization.substring(BEARER.length()));
    }
}
