package software.ulpgc.chess.infrastructure.adapters;

import io.javalin.http.Context;
import software.ulpgc.chess.architecture.Operation;
import software.ulpgc.chess.architecture.Operation.Output;
import software.ulpgc.chess.architecture.Operation.Status;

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
