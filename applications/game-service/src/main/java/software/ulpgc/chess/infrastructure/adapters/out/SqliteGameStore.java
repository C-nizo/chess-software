package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.GameId;
import software.ulpgc.chess.architecture.ports.out.GameStore;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class SqliteGameStore implements GameStore {
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS games (
                id TEXT PRIMARY KEY,
                version INTEGER NOT NULL,
                game TEXT NOT NULL,
                updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""";
    private static final String SELECT = "SELECT game FROM games WHERE id = ?";
    private static final String INSERT = "INSERT INTO games (game, version, id) VALUES (?, ?, ?) ON CONFLICT (id) DO NOTHING";
    private static final String UPDATE = """
            UPDATE games SET game = ?, version = ?, updated_at = CURRENT_TIMESTAMP
            WHERE id = ? AND version = ?""";

    private final String url;

    private SqliteGameStore(Path database) {
        this.url = "jdbc:sqlite:" + database + "?journal_mode=WAL&busy_timeout=5000";
    }

    public static SqliteGameStore at(Path database) {
        createParentOf(database.toAbsolutePath());
        SqliteGameStore store = new SqliteGameStore(database);
        store.createTable();
        return store;
    }

    @Override
    public Optional<String> load(GameId id) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(SELECT)) {
            statement.setString(1, id.value());
            ResultSet result = statement.executeQuery();
            return result.next() ? Optional.of(result.getString("game")) : Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Game could not be loaded", e);
        }
    }

    @Override
    public boolean save(GameId id, String serializedGame, int version) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(version == 0 ? INSERT : UPDATE)) {
            statement.setString(1, serializedGame);
            statement.setInt(2, version);
            statement.setString(3, id.value());
            if (version > 0) statement.setInt(4, version - 1);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Game could not be saved", e);
        }
    }

    private void createTable() {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute(CREATE_TABLE);
        } catch (SQLException e) {
            throw new IllegalStateException("Game database could not be created", e);
        }
    }

    private static void createParentOf(Path database) {
        try {
            Files.createDirectories(database.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }
}
