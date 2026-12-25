package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.Alias;
import software.ulpgc.chess.architecture.model.Password;
import software.ulpgc.chess.architecture.ports.in.Operation.Input;

record Credentials(Alias alias, Password password) {

    static Credentials from(Input input, Failure failureWhenInvalid) {
        String alias = input.require("alias");
        String password = input.require("password");
        try {
            return new Credentials(new Alias(alias), new Password(password));
        } catch (IllegalArgumentException e) {
            throw new OperationException(failureWhenInvalid);
        }
    }
}
