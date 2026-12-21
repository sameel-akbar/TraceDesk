package com.tracedesk.db;

import com.tracedesk.util.AppPaths;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class DatabaseManager {
    private final String jdbcUrl;

    public DatabaseManager() {
        try {
            AppPaths.ensureDirectories();
        } catch (IOException e) {
            throw new IllegalStateException("TraceDesk cannot create its data folders.", e);
        }
        this.jdbcUrl = "jdbc:sqlite:" + AppPaths.database();
    }

    public void initialize() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                    "SQLite JDBC is missing. Run TraceDesk through run.bat so the required library can be prepared.", e);
        }

        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL UNIQUE COLLATE NOCASE,
                        password_hash TEXT NOT NULL,
                        salt TEXT NOT NULL,
                        full_name TEXT NOT NULL,
                        email TEXT NOT NULL DEFAULT '',
                        role TEXT NOT NULL,
                        active INTEGER NOT NULL DEFAULT 1,
                        must_change_password INTEGER NOT NULL DEFAULT 0,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """);

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        record_key TEXT UNIQUE,
                        type TEXT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        location TEXT NOT NULL,
                        event_date TEXT NOT NULL,
                        reporter_name TEXT NOT NULL,
                        contact TEXT NOT NULL DEFAULT '',
                        reporter_user_id INTEGER,
                        photo_path TEXT,
                        status TEXT NOT NULL DEFAULT 'OPEN',
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL,
                        FOREIGN KEY (reporter_user_id) REFERENCES users(id) ON DELETE SET NULL
                    )
                    """);

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS claims (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        record_key TEXT UNIQUE,
                        item_id INTEGER NOT NULL,
                        claimant_name TEXT NOT NULL,
                        claimant_contact TEXT NOT NULL DEFAULT '',
                        proof TEXT NOT NULL,
                        claim_date TEXT NOT NULL,
                        created_by_user_id INTEGER,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL,
                        FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE,
                        FOREIGN KEY (created_by_user_id) REFERENCES users(id) ON DELETE SET NULL
                    )
                    """);

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        type TEXT NOT NULL DEFAULT 'INFO',
                        is_read INTEGER NOT NULL DEFAULT 0,
                        related_item_id INTEGER,
                        dedupe_key TEXT,
                        created_at TEXT NOT NULL,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                        FOREIGN KEY (related_item_id) REFERENCES items(id) ON DELETE CASCADE
                    )
                    """);

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS settings (
                        setting_key TEXT PRIMARY KEY,
                        setting_value TEXT NOT NULL DEFAULT '',
                        updated_at TEXT NOT NULL
                    )
                    """);
        }

        migrateExistingSchema();
        removeRetiredIntegrationData();
        backfillRecordKeys();
        removeDuplicateNotificationKeys();
        createIndexes();
        insertDefaultSettings();
    }

    public Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(jdbcUrl);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
            statement.execute("PRAGMA journal_mode = WAL");
        }
        return connection;
    }

    public <T> T transaction(SqlWork<T> work) throws SQLException {
        try (Connection connection = getConnection()) {
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (Exception e) {
                connection.rollback();
                if (e instanceof SQLException sqlException) {
                    throw sqlException;
                }
                throw new SQLException(e.getMessage(), e);
            } finally {
                connection.setAutoCommit(previousAutoCommit);
            }
        }
    }

    /**
     * Adds every column needed by the current application without deleting older data.
     * This allows the upgraded TraceDesk to open databases produced by earlier editions.
     */
    private void migrateExistingSchema() throws SQLException {
        ensureColumn("users", "username", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("users", "password_hash", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("users", "salt", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("users", "full_name", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("users", "email", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("users", "role", "TEXT NOT NULL DEFAULT 'USER'");
        ensureColumn("users", "active", "INTEGER NOT NULL DEFAULT 1");
        ensureColumn("users", "must_change_password", "INTEGER NOT NULL DEFAULT 0");
        ensureColumn("users", "created_at", "TEXT");
        ensureColumn("users", "updated_at", "TEXT");

        ensureColumn("items", "record_key", "TEXT");
        ensureColumn("items", "type", "TEXT NOT NULL DEFAULT 'LOST'");
        ensureColumn("items", "name", "TEXT NOT NULL DEFAULT 'Unnamed item'");
        ensureColumn("items", "category", "TEXT NOT NULL DEFAULT 'Other'");
        ensureColumn("items", "description", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("items", "location", "TEXT NOT NULL DEFAULT 'Unknown'");
        ensureColumn("items", "event_date", "TEXT");
        ensureColumn("items", "reporter_name", "TEXT NOT NULL DEFAULT 'Unknown'");
        ensureColumn("items", "contact", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("items", "reporter_user_id", "INTEGER");
        ensureColumn("items", "photo_path", "TEXT");
        ensureColumn("items", "status", "TEXT NOT NULL DEFAULT 'OPEN'");
        ensureColumn("items", "created_at", "TEXT");
        ensureColumn("items", "updated_at", "TEXT");

        ensureColumn("claims", "record_key", "TEXT");
        ensureColumn("claims", "item_id", "INTEGER");
        ensureColumn("claims", "claimant_name", "TEXT NOT NULL DEFAULT 'Unknown'");
        ensureColumn("claims", "claimant_contact", "TEXT NOT NULL DEFAULT ''");
        ensureColumn("claims", "proof", "TEXT NOT NULL DEFAULT 'Not recorded'");
        ensureColumn("claims", "claim_date", "TEXT");
        ensureColumn("claims", "created_by_user_id", "INTEGER");
        ensureColumn("claims", "created_at", "TEXT");
        ensureColumn("claims", "updated_at", "TEXT");

        migrateLegacyRecordKeys();

        String now = LocalDateTime.now().toString();
        String today = LocalDate.now().toString();
        try (Connection connection = getConnection()) {
            if (hasColumn("items", "date")) {
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate(
                            "UPDATE items SET event_date = date "
                                    + "WHERE (event_date IS NULL OR TRIM(event_date) = '') "
                                    + "AND date IS NOT NULL AND TRIM(date) <> ''");
                }
            }
            if (hasColumn("claims", "date")) {
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate(
                            "UPDATE claims SET claim_date = date "
                                    + "WHERE (claim_date IS NULL OR TRIM(claim_date) = '') "
                                    + "AND date IS NOT NULL AND TRIM(date) <> ''");
                }
            }

            try (PreparedStatement users = connection.prepareStatement("""
                    UPDATE users
                    SET created_at = CASE WHEN created_at IS NULL OR TRIM(created_at) = '' THEN ? ELSE created_at END,
                        updated_at = CASE WHEN updated_at IS NULL OR TRIM(updated_at) = '' THEN
                            CASE WHEN created_at IS NULL OR TRIM(created_at) = '' THEN ? ELSE created_at END
                            ELSE updated_at END,
                        role = CASE UPPER(TRIM(COALESCE(role, '')))
                            WHEN 'ADMIN' THEN 'ADMIN'
                            WHEN 'ADMINISTRATOR' THEN 'ADMIN'
                            WHEN 'STAFF' THEN 'STAFF'
                            ELSE 'USER' END
                    """)) {
                users.setString(1, now);
                users.setString(2, now);
                users.executeUpdate();
            }

            try (PreparedStatement items = connection.prepareStatement("""
                    UPDATE items
                    SET event_date = CASE WHEN event_date IS NULL OR TRIM(event_date) = '' THEN ? ELSE event_date END,
                        created_at = CASE WHEN created_at IS NULL OR TRIM(created_at) = '' THEN ? ELSE created_at END,
                        updated_at = CASE WHEN updated_at IS NULL OR TRIM(updated_at) = '' THEN
                            CASE WHEN created_at IS NULL OR TRIM(created_at) = '' THEN ? ELSE created_at END
                            ELSE updated_at END,
                        type = CASE UPPER(TRIM(COALESCE(type, ''))) WHEN 'FOUND' THEN 'FOUND' ELSE 'LOST' END,
                        status = CASE UPPER(TRIM(COALESCE(status, ''))) WHEN 'CLAIMED' THEN 'CLAIMED' ELSE 'OPEN' END
                    """)) {
                items.setString(1, today);
                items.setString(2, now);
                items.setString(3, now);
                items.executeUpdate();
            }

            try (PreparedStatement claims = connection.prepareStatement("""
                    UPDATE claims
                    SET claim_date = CASE WHEN claim_date IS NULL OR TRIM(claim_date) = '' THEN ? ELSE claim_date END,
                        created_at = CASE WHEN created_at IS NULL OR TRIM(created_at) = '' THEN ? ELSE created_at END,
                        updated_at = CASE WHEN updated_at IS NULL OR TRIM(updated_at) = '' THEN
                            CASE WHEN created_at IS NULL OR TRIM(created_at) = '' THEN ? ELSE created_at END
                            ELSE updated_at END
                    """)) {
                claims.setString(1, today);
                claims.setString(2, now);
                claims.setString(3, now);
                claims.executeUpdate();
            }
        }
    }

    private void migrateLegacyRecordKeys() throws SQLException {
        copyLegacyRecordKey("items");
        copyLegacyRecordKey("claims");
    }

    private void copyLegacyRecordKey(String table) throws SQLException {
        if (!hasColumn(table, "sync_id")) {
            return;
        }
        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE " + table
                    + " SET record_key = sync_id"
                    + " WHERE (record_key IS NULL OR TRIM(record_key) = '')"
                    + " AND sync_id IS NOT NULL AND TRIM(sync_id) <> ''");
        }
    }

    private void removeRetiredIntegrationData() throws SQLException {
        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS sync_log");
            statement.execute("DROP TABLE IF EXISTS deleted_records");
            statement.execute("DROP INDEX IF EXISTS idx_items_sync_id");
            statement.execute("DROP INDEX IF EXISTS idx_claims_sync_id");
            statement.execute("DROP INDEX IF EXISTS idx_deleted_records_time");
            statement.executeUpdate("DELETE FROM settings "
                    + "WHERE setting_key LIKE 'email.%' OR setting_key LIKE 'cloud.%'");
            statement.executeUpdate("DELETE FROM notifications "
                    + "WHERE user_id IS NULL OR UPPER(TRIM(type)) IN ('EMAIL', 'CLOUD')");
        }
    }

    private boolean hasColumn(String table, String column) throws SQLException {
        return tableColumns(table).contains(column.toLowerCase());
    }

    private Set<String> tableColumns(String table) throws SQLException {
        Set<String> columns = new HashSet<>();
        try (Connection connection = getConnection(); Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (resultSet.next()) {
                columns.add(resultSet.getString("name").toLowerCase());
            }
        }
        return columns;
    }

    private void ensureColumn(String table, String column, String definition) throws SQLException {
        if (!hasColumn(table, column)) {
            try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            }
        }
    }

    private void removeDuplicateNotificationKeys() throws SQLException {
        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    DELETE FROM notifications
                    WHERE dedupe_key IS NOT NULL
                      AND id NOT IN (
                          SELECT MIN(id)
                          FROM notifications
                          WHERE dedupe_key IS NOT NULL
                          GROUP BY user_id, dedupe_key
                      )
                    """);
        }
    }

    private void createIndexes() throws SQLException {
        try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_users_username_nocase "
                    + "ON users(username COLLATE NOCASE)");
            statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_items_record_key ON items(record_key)");
            statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_claims_record_key ON claims(record_key)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_items_search ON items(type, status, category, event_date)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_items_reporter_user ON items(reporter_user_id)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_notifications_user_read ON notifications(user_id, is_read)");
            statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_notifications_dedupe "
                    + "ON notifications(user_id, dedupe_key) WHERE dedupe_key IS NOT NULL");
        }
    }

    private void backfillRecordKeys() throws SQLException {
        backfillTableRecordKeys("items");
        backfillTableRecordKeys("claims");
    }

    private void backfillTableRecordKeys(String table) throws SQLException {
        Set<String> usedKeys = new HashSet<>();
        List<Long> rowsToRepair = new ArrayList<>();
        try (Connection connection = getConnection();
             PreparedStatement select = connection.prepareStatement(
                     "SELECT id, record_key FROM " + table + " ORDER BY id");
             ResultSet resultSet = select.executeQuery()) {
            while (resultSet.next()) {
                long id = resultSet.getLong("id");
                String key = resultSet.getString("record_key");
                String normalized = key == null ? "" : key.trim();
                if (normalized.isEmpty() || !usedKeys.add(normalized)) {
                    rowsToRepair.add(id);
                }
            }
        }

        if (rowsToRepair.isEmpty()) {
            return;
        }

        try (Connection connection = getConnection();
             PreparedStatement update = connection.prepareStatement(
                     "UPDATE " + table + " SET record_key = ? WHERE id = ?")) {
            for (long id : rowsToRepair) {
                String key;
                do {
                    key = UUID.randomUUID().toString();
                } while (!usedKeys.add(key));
                update.setString(1, key);
                update.setLong(2, id);
                update.addBatch();
            }
            update.executeBatch();
        }
    }

    private void insertDefaultSettings() throws SQLException {
        String[][] defaults = {
                {"notification.system_tray", "true"},
                {"background.match_interval_seconds", "60"},
                {"background.backup_interval_seconds", "300"}
        };
        String now = LocalDateTime.now().toString();
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "INSERT OR IGNORE INTO settings(setting_key, setting_value, updated_at) VALUES(?, ?, ?)")) {
            for (String[] entry : defaults) {
                statement.setString(1, entry[0]);
                statement.setString(2, entry[1]);
                statement.setString(3, now);
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws Exception;
    }
}
