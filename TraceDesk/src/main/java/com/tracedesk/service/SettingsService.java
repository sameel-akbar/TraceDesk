package com.tracedesk.service;

import com.tracedesk.db.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Stores local application preferences in the existing SQLite database. */
public class SettingsService {
    public static final String SYSTEM_TRAY = "notification.system_tray";
    public static final String MATCH_INTERVAL_SECONDS = "background.match_interval_seconds";
    public static final String BACKUP_INTERVAL_SECONDS = "background.backup_interval_seconds";

    private final DatabaseManager databaseManager;

    public SettingsService(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public String get(String key, String defaultValue) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT setting_value FROM settings WHERE setting_key = ?")) {
            statement.setString(1, key);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : defaultValue;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to read application settings.", e);
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key, Boolean.toString(defaultValue));
        if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }

    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, Integer.toString(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public int getIntInRange(String key, int defaultValue, int minimum, int maximum) {
        int value = getInt(key, defaultValue);
        return Math.max(minimum, Math.min(maximum, value));
    }

    public void put(String key, String value) throws SQLException {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("A setting key is required.");
        }
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO settings(setting_key, setting_value, updated_at) VALUES(?, ?, ?)
                     ON CONFLICT(setting_key) DO UPDATE SET setting_value = excluded.setting_value,
                         updated_at = excluded.updated_at
                     """)) {
            statement.setString(1, key.trim());
            statement.setString(2, value == null ? "" : value);
            statement.setString(3, LocalDateTime.now().toString());
            statement.executeUpdate();
        }
    }

    public GeneralSettings generalSettings() {
        return new GeneralSettings(
                getBoolean(SYSTEM_TRAY, true),
                getIntInRange(MATCH_INTERVAL_SECONDS, 60, 30, 3600),
                getIntInRange(BACKUP_INTERVAL_SECONDS, 300, 60, 86400));
    }

    public void saveGeneralSettings(GeneralSettings settings) throws SQLException {
        if (settings == null) {
            throw new IllegalArgumentException("Application settings are required.");
        }
        if (settings.matchIntervalSeconds() < 30 || settings.matchIntervalSeconds() > 3600) {
            throw new IllegalArgumentException("Match-check interval must be between 30 and 3,600 seconds.");
        }
        if (settings.backupIntervalSeconds() < 60 || settings.backupIntervalSeconds() > 86400) {
            throw new IllegalArgumentException("Backup interval must be between 60 and 86,400 seconds.");
        }
        put(SYSTEM_TRAY, Boolean.toString(settings.systemTrayEnabled()));
        put(MATCH_INTERVAL_SECONDS, Integer.toString(settings.matchIntervalSeconds()));
        put(BACKUP_INTERVAL_SECONDS, Integer.toString(settings.backupIntervalSeconds()));
    }

    public record GeneralSettings(boolean systemTrayEnabled,
                                  int matchIntervalSeconds,
                                  int backupIntervalSeconds) {
    }
}
