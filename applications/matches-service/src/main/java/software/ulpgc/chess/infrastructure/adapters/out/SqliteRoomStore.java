package software.ulpgc.chess.infrastructure.adapters.out;

import software.ulpgc.chess.architecture.model.PlayerId;
import software.ulpgc.chess.architecture.model.Room;
import software.ulpgc.chess.architecture.model.RoomId;
import software.ulpgc.chess.architecture.ports.out.RoomStore;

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

public class SqliteRoomStore implements RoomStore {
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS rooms (
                id TEXT PRIMARY KEY,
                white TEXT NOT NULL,
                black TEXT CHECK (black <> white),
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""";
    private static final String SELECT = "SELECT white, black FROM rooms WHERE id = ?";
    private static final String INSERT = "INSERT INTO rooms (id, white, black) VALUES (?, ?, ?)";
    private static final String OCCUPY_BLACK = "UPDATE rooms SET black = ? WHERE id = ? AND black IS NULL";

    private final String url;

    private SqliteRoomStore(Path database) {
        this.url = "jdbc:sqlite:" + database + "?journal_mode=WAL&busy_timeout=5000";
    }

    public static SqliteRoomStore at(Path database) {
        createParentOf(database.toAbsolutePath());
        SqliteRoomStore store = new SqliteRoomStore(database);
        store.createTable();
        return store;
    }

    @Override
    public void create(Room room) {
        update(INSERT, room.id().value(), room.white().value(), room.black().map(PlayerId::value).orElse(null));
    }

    @Override
    public Optional<Room> find(RoomId id) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(SELECT)) {
            statement.setString(1, id.value());
            ResultSet result = statement.executeQuery();
            return result.next() ? Optional.of(roomIn(result, id)) : Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Room could not be loaded", e);
        }
    }

    @Override
    public boolean occupyBlack(RoomId id, PlayerId player) {
        return update(OCCUPY_BLACK, player.value(), id.value()) == 1;
    }

    private int update(String sql, String... parameters) {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) statement.setString(i + 1, parameters[i]);
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Room could not be saved", e);
        }
    }

    private Room roomIn(ResultSet result, RoomId id) throws SQLException {
        return new Room(
                id,
                new PlayerId(result.getString("white")),
                Optional.ofNullable(result.getString("black")).map(PlayerId::new)
        );
    }

    private void createTable() {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.execute(CREATE_TABLE);
        } catch (SQLException e) {
            throw new IllegalStateException("Room database could not be created", e);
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
