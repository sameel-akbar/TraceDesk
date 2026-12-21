package com.tracedesk.service;

import com.tracedesk.db.DatabaseManager;
import com.tracedesk.model.AppNotification;
import com.tracedesk.model.NotificationType;
import com.tracedesk.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Persists notifications for a specific local TraceDesk account. */
public class NotificationService {
    private final DatabaseManager databaseManager;

    public NotificationService(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public boolean createIfAbsent(Long userId, String title, String message, NotificationType type,
                                  Long relatedItemId, String dedupeKey) throws SQLException {
        long targetUserId = requireUserId(userId);
        String safeTitle = requiredSingleLine(title, 160, "Notification title");
        String safeMessage = requiredText(message, 2000, "Notification message");
        NotificationType safeType = type == null ? NotificationType.INFO : type;
        String safeDedupeKey = optionalSingleLine(dedupeKey, 300, "Notification key");
        if (relatedItemId != null && relatedItemId <= 0) {
            relatedItemId = null;
        }

        String sql = """
                INSERT OR IGNORE INTO notifications(user_id, title, message, type, is_read,
                                                    related_item_id, dedupe_key, created_at)
                VALUES(?, ?, ?, ?, 0, ?, ?, ?)
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, targetUserId);
            statement.setString(2, safeTitle);
            statement.setString(3, safeMessage);
            statement.setString(4, safeType.name());
            if (relatedItemId == null) {
                statement.setNull(5, java.sql.Types.INTEGER);
            } else {
                statement.setLong(5, relatedItemId);
            }
            statement.setString(6, safeDedupeKey);
            statement.setString(7, LocalDateTime.now().toString());
            return statement.executeUpdate() > 0;
        }
    }

    public void create(Long userId, String title, String message, NotificationType type,
                       Long relatedItemId) throws SQLException {
        createIfAbsent(userId, title, message, type, relatedItemId, null);
    }

    public List<AppNotification> listForUser(User user, int limit) throws SQLException {
        long userId = requireUser(user);
        int safeLimit = Math.max(1, Math.min(limit, 1000));
        List<AppNotification> notifications = new ArrayList<>();
        String sql = """
                SELECT * FROM notifications
                WHERE user_id = ?
                ORDER BY is_read ASC, created_at DESC, id DESC
                LIMIT ?
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setInt(2, safeLimit);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    notifications.add(map(resultSet));
                }
            }
        }
        return notifications;
    }

    public int unreadCount(User user) throws SQLException {
        long userId = requireUser(user);
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT COUNT(*) FROM notifications
                     WHERE user_id = ? AND is_read = 0
                     """)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    public void markRead(long id, User user) throws SQLException {
        if (id <= 0) {
            return;
        }
        long userId = requireUser(user);
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     UPDATE notifications SET is_read = 1
                     WHERE id = ? AND user_id = ?
                     """)) {
            statement.setLong(1, id);
            statement.setLong(2, userId);
            statement.executeUpdate();
        }
    }

    public void markAllRead(User user) throws SQLException {
        long userId = requireUser(user);
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     UPDATE notifications SET is_read = 1
                     WHERE user_id = ?
                     """)) {
            statement.setLong(1, userId);
            statement.executeUpdate();
        }
    }

    public void clearRead(User user) throws SQLException {
        long userId = requireUser(user);
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     DELETE FROM notifications
                     WHERE is_read = 1 AND user_id = ?
                     """)) {
            statement.setLong(1, userId);
            statement.executeUpdate();
        }
    }

    private long requireUser(User user) {
        return requireUserId(user == null ? null : user.getId());
    }

    private long requireUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("A valid notification recipient is required.");
        }
        return userId;
    }

    private String requiredSingleLine(String value, int max, String field) {
        String safe = requiredText(value, max, field);
        if (safe.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(field + " must be a single line.");
        }
        return safe;
    }

    private String optionalSingleLine(String value, int max, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return requiredSingleLine(value, max, field);
    }

    private String requiredText(String value, int max, String field) {
        String safe = value == null ? "" : value.trim();
        if (safe.isEmpty()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        if (safe.length() > max) {
            throw new IllegalArgumentException(field + " cannot exceed " + max + " characters.");
        }
        return safe;
    }

    private AppNotification map(ResultSet resultSet) throws SQLException {
        AppNotification notification = new AppNotification();
        notification.setId(resultSet.getLong("id"));
        long userId = resultSet.getLong("user_id");
        notification.setUserId(resultSet.wasNull() ? null : userId);
        notification.setTitle(resultSet.getString("title"));
        notification.setMessage(resultSet.getString("message"));
        try {
            notification.setType(NotificationType.valueOf(resultSet.getString("type")));
        } catch (IllegalArgumentException | NullPointerException e) {
            notification.setType(NotificationType.INFO);
        }
        notification.setRead(resultSet.getBoolean("is_read"));
        long itemId = resultSet.getLong("related_item_id");
        notification.setRelatedItemId(resultSet.wasNull() ? null : itemId);
        notification.setDedupeKey(resultSet.getString("dedupe_key"));
        try {
            notification.setCreatedAt(LocalDateTime.parse(resultSet.getString("created_at")));
        } catch (DateTimeParseException | NullPointerException e) {
            notification.setCreatedAt(LocalDateTime.now());
        }
        return notification;
    }
}
