package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.out.AccountSerializer;

public class RetrieveSessionOperation implements Operation {
    private final Authentication authentication;
    private final AccountSerializer serializer;

    public RetrieveSessionOperation(Authentication authentication, AccountSerializer serializer) {
        this.authentication = authentication;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        return Output.ok(serializer.serializeActiveSession(authentication.sessionIn(input)));
    }
}
