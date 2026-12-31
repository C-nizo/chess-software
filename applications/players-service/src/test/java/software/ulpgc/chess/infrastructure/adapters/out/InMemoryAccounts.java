package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.*;
import software.ulpgc.chess.architecture.ports.out.PlayerStore;
import software.ulpgc.chess.architecture.ports.out.SessionStore;
import software.ulpgc.chess.architecture.ports.out.UserStore;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryAccounts implements UserStore, SessionStore {
    private final Map<PlayerId, Player> players = new HashMap<>();
    private final Map<UserId, User> users = new HashMap<>();
    private final Map<SessionToken, Session> sessions = new HashMap<>();

    public PlayerStore players() {
        return this::playerWith;
    }

    @Override
    public synchronized boolean register(User user, Player player) {
        if (find(player.alias()).isPresent()) return false;
        players.put(player.id(), player);
        users.put(user.id(), user);
        return true;
    }

    @Override
    public synchronized Optional<User> find(Alias alias) {
        return users.values().stream()
                .filter(user -> players.get(user.player()).alias().value().equalsIgnoreCase(alias.value()))
                .findFirst();
    }

    @Override
    public synchronized void deactivate(UserId id) {
        users.computeIfPresent(id, (key, user) -> new User(id, user.player(), user.passwordHash(), false));
    }

    @Override
    public synchronized void open(Session session) {
        sessions.put(session.token(), session);
    }

    @Override
    public synchronized Optional<Session> findActive(SessionToken token) {
        return Optional.ofNullable(sessions.get(token)).filter(session -> users.get(session.user()).isActive());
    }

    @Override
    public synchronized void close(SessionToken token) {
        sessions.remove(token);
    }

    private synchronized Optional<Player> playerWith(PlayerId id) {
        return Optional.ofNullable(players.get(id));
    }
}
