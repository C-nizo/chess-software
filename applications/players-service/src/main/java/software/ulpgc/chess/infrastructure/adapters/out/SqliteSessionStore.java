package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Session;
import software.ulpgc.chess.architecture.model.SessionToken;
import software.ulpgc.chess.architecture.model.UserId;
import software.ulpgc.chess.architecture.ports.out.SessionStore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class SqliteSessionStore implements SessionStore {
    private static final String INSERT = "INSERT INTO sessions (token, user_id) VALUES (?, ?)";
    private static final String DELETE = "DELETE FROM sessions WHERE token = ?";
    private static final String SELECT_ACTIVE = """
            SELECT users.id, users.player_id
            FROM sessions JOIN users ON users.id = sessions.user_id
            WHERE sessions.token = ? AND users.active = 1""";
    private final SqliteDatabase database;

    public SqliteSessionStore(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public void open(Session session) {
        update(INSERT, session.token().value(), session.user().value());
    }

    @Override
    public Optional<Session> findActive(SessionToken token) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT_ACTIVE)) {
            statement.setString(1, token.value());
            ResultSet result = statement.executeQuery();
            return result.next() ? Optional.of(sessionIn(result, token)) : Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Session could not be loaded", e);
        }
    }

    @Override
    public void close(SessionToken token) {
        update(DELETE, token.value());
    }

    private void update(String sql, String... parameters) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) statement.setString(i + 1, parameters[i]);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Session could not be updated", e);
        }
    }

    private Session sessionIn(ResultSet result, SessionToken token) throws SQLException {
        return new Session(token, new UserId(result.getString("id")), new PlayerId(result.getString("player_id")));
    }
}
