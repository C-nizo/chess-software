package software.ulpgc.chess.architecture.operations;

import software.ulpgc.chess.architecture.Failure;
import software.ulpgc.chess.architecture.OperationException;
import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.User;
import software.ulpgc.chess.architecture.model.UserId;
import software.ulpgc.chess.architecture.ports.in.Operation;
import software.ulpgc.chess.architecture.ports.out.AccountSerializer;
import software.ulpgc.chess.architecture.ports.out.PasswordHasher;
import software.ulpgc.chess.architecture.ports.out.UserStore;

public class RegisterUserOperation implements Operation {
    private final UserStore users;
    private final PasswordHasher hasher;
    private final AccountSerializer serializer;

    public RegisterUserOperation(UserStore users, PasswordHasher hasher, AccountSerializer serializer) {
        this.users = users;
        this.hasher = hasher;
        this.serializer = serializer;
    }

    @Override
    public Output execute(Input input) {
        Credentials credentials = Credentials.from(input, Failure.INVALID_REQUEST);
        Player player = new Player(PlayerId.random(), credentials.alias());
        User user = new User(UserId.random(), player.id(), hasher.hash(credentials.password()), true);
        if (!users.register(user, player)) throw new OperationException(Failure.ALIAS_TAKEN);
        return Output.created(serializer.serializeRegistration(user, player));
    }
}
