package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.Alias;
import software.ulpgc.chess.architecture.model.Player;
import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.ports.out.PlayerStore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class SqlitePlayerStore implements PlayerStore {
    private static final String SELECT = "SELECT alias FROM players WHERE id = ?";
    private final SqliteDatabase database;

    public SqlitePlayerStore(SqliteDatabase database) {
        this.database = database;
    }

    @Override
    public Optional<Player> find(PlayerId id) {
        try (Connection connection = database.connect();
             PreparedStatement statement = connection.prepareStatement(SELECT)) {
            statement.setString(1, id.value());
            ResultSet players = statement.executeQuery();
            return players.next() ? Optional.of(new Player(id, new Alias(players.getString("alias")))) : Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Player could not be loaded", e);
        }
    }
}
