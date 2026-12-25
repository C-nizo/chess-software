package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.out.UserStore;

public class DeactivateUserOperation implements Operation {
    private final Authentication authentication;
    private final UserStore users;

    public DeactivateUserOperation(Authentication authentication, UserStore users) {
        this.authentication = authentication;
        this.users = users;
    }

    @Override
    public Output execute(Input input) {
        users.deactivate(authentication.sessionIn(input).user());
        return Output.noContent();
    }
}
