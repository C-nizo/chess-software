package software.ulpgc.chess.infrastructure.adapters.out;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public class SqliteDatabase {
    private static final List<String> TABLES = List.of(
            """
            CREATE TABLE IF NOT EXISTS players (
                id TEXT PRIMARY KEY,
                alias TEXT NOT NULL UNIQUE COLLATE NOCASE
            )""",
            """
            CREATE TABLE IF NOT EXISTS users (
                id TEXT PRIMARY KEY,
                player_id TEXT NOT NULL UNIQUE REFERENCES players (id),
                password_hash TEXT NOT NULL,
                active INTEGER NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS sessions (
                token TEXT PRIMARY KEY,
                user_id TEXT NOT NULL REFERENCES users (id),
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )"""
    );
    private final String url;

    private SqliteDatabase(Path file) {
        this.url = "jdbc:sqlite:" + file + "?journal_mode=WAL&busy_timeout=5000&foreign_keys=true";
    }

    public static SqliteDatabase at(Path file) {
        createParentOf(file.toAbsolutePath());
        SqliteDatabase database = new SqliteDatabase(file);
        database.createTables();
        return database;
    }

    Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void createTables() {
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            for (String table : TABLES) statement.execute(table);
        } catch (SQLException e) {
            throw new IllegalStateException("Players database could not be created", e);
        }
    }

    private static void createParentOf(Path file) {
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
