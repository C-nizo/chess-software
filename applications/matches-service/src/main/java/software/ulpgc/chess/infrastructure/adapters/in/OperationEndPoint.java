package software.ulpgc.chess.infrastructure.adapters.in;

import io.javalin.http.Context;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.in.Operation.Output;
import software.ulpgc.chess.architecture.ports.in.Operation.Status;

public class OperationEndPoint {
    private final Operation operation;

    private OperationEndPoint(Operation operation) {
        this.operation = operation;
    }

    public static OperationEndPoint use(Operation operation) {
        return new OperationEndPoint(operation);
    }

    public void execute(Context context) {
        Output output = operation.execute(new JavalinContextInput(context));
        context.status(output.status() == Status.Created ? 201 : 200)
                .contentType("application/json")
                .result(output.result());
    }
}
