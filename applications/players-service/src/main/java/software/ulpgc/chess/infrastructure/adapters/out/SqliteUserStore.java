package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.Alias;
import software.ulpgc.chess.architecture.model.PasswordHash;
import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.User;
import software.ulpgc.chess.architecture.model.UserId;
import software.ulpgc.chess.architecture.ports.out.UserStore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class SqliteUserStore implements UserStore {
    private static final String INSERT_PLAYER = "INSERT INTO players (id, alias) VALUES (?, ?) ON CONFLICT (alias) DO NOTHING";
    private static final String INSERT_USER = "INSERT INTO users (id, player_id, password_hash, active) VALUES (?, ?, ?, ?)";
    private static final String SELECT = """
            SELECT users.id, users.player_id, users.password_hash, users.active
            FROM users JOIN players ON players.id = users.player_id
            WHERE players.alias = ?""";
    private static final String DEACTIVATE = "UPDATE users SET active = 0 WHERE id = ?";

    private final SqliteDatabase database;

    public SqliteUserStore(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public boolean register(User user, Player player) {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            if (!insert(player, connection)) return false;
            insert(user, connection);
            connection.commit();
            return true;
        } catch (SQLException e) {
            throw new IllegalStateException("User could not be registered", e);
        }
    }

    @Override
    public Optional<User> find(Alias alias) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT)) {
            statement.setString(1, alias.value());
            ResultSet result = statement.executeQuery();
            return result.next() ? Optional.of(userIn(result)) : Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("User could not be loaded", e);
        }
    }

    @Override
    public void deactivate(UserId id) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(DEACTIVATE)) {
            statement.setString(1, id.value());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("User could not be deactivated", e);
        }
    }

    private boolean insert(Player player, Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_PLAYER)) {
            statement.setString(1, player.id().value());
            statement.setString(2, player.alias().value());
            return statement.executeUpdate() == 1;
        }
    }

    private void insert(User user, Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_USER)) {
            statement.setString(1, user.id().value());
            statement.setString(2, user.player().value());
            statement.setString(3, user.passwordHash().value());
            statement.setBoolean(4, user.isActive());
            statement.executeUpdate();
        }
    }

    private User userIn(ResultSet result) throws SQLException {
        return new User(
                new UserId(result.getString("id")),
                new PlayerId(result.getString("player_id")),
                new PasswordHash(result.getString("password_hash")),
                result.getBoolean("active")
        );
    }
}
