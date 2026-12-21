package com.tracedesk.service;

import com.tracedesk.db.DatabaseManager;
import com.tracedesk.model.Role;
import com.tracedesk.model.User;
import com.tracedesk.util.PasswordUtil;
import com.tracedesk.util.ValidationException;
import com.tracedesk.util.Validator;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AuthService {
    public static final String DEFAULT_ADMIN_USERNAME = "admin";
    public static final String DEFAULT_ADMIN_PASSWORD = "Admin@123";

    private final DatabaseManager databaseManager;

    public AuthService(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public void ensureDefaultAdmin() throws SQLException {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT COUNT(*) FROM users
                     WHERE role = 'ADMIN' AND active = 1
                       AND TRIM(username) <> '' AND TRIM(password_hash) <> '' AND TRIM(salt) <> ''
                     """);
             ResultSet resultSet = statement.executeQuery()) {
            if (resultSet.next() && resultSet.getLong(1) > 0) {
                return;
            }
        }

        Long existingAdminId = null;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT id FROM users WHERE username = ? COLLATE NOCASE")) {
            statement.setString(1, DEFAULT_ADMIN_USERNAME);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) existingAdminId = resultSet.getLong(1);
            }
        }

        if (existingAdminId != null) {
            char[] password = DEFAULT_ADMIN_PASSWORD.toCharArray();
            PasswordUtil.PasswordHash passwordHash;
            try {
                passwordHash = PasswordUtil.hash(password);
            } finally {
                Arrays.fill(password, '\0');
            }
            String now = LocalDateTime.now().toString();
            try (Connection connection = databaseManager.getConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         UPDATE users
                         SET password_hash = ?, salt = ?,
                             full_name = CASE WHEN TRIM(COALESCE(full_name, '')) = ''
                                              THEN 'TraceDesk Administrator' ELSE full_name END,
                             role = 'ADMIN', active = 1, must_change_password = 1, updated_at = ?
                         WHERE id = ?
                         """)) {
                statement.setString(1, passwordHash.hash());
                statement.setString(2, passwordHash.salt());
                statement.setString(3, now);
                statement.setLong(4, existingAdminId);
                statement.executeUpdate();
            }
            return;
        }

        User admin = new User();
        admin.setUsername(DEFAULT_ADMIN_USERNAME);
        admin.setFullName("TraceDesk Administrator");
        admin.setEmail("");
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        try {
            createUserInternal(admin, DEFAULT_ADMIN_PASSWORD.toCharArray(), true);
        } catch (ValidationException e) {
            throw new SQLException("Unable to create the default administrator account.", e);
        }
    }

    public User authenticate(String username, char[] password) throws SQLException, ValidationException {
        String normalized = Validator.username(username);
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM users WHERE username = ? COLLATE NOCASE")) {
            statement.setString(1, normalized);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new ValidationException("Incorrect username or password.");
                }
                if (!resultSet.getBoolean("active")) {
                    throw new ValidationException("This account has been disabled. Contact an administrator.");
                }
                if (!PasswordUtil.verify(password, resultSet.getString("password_hash"), resultSet.getString("salt"))) {
                    throw new ValidationException("Incorrect username or password.");
                }
                return mapUser(resultSet);
            }
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    public User createUser(User user, char[] password) throws SQLException, ValidationException {
        return createUserInternal(user, password, false);
    }

    private User createUserInternal(User user, char[] password, boolean mustChangePassword) throws SQLException, ValidationException {
        if (user == null) {
            throw new ValidationException("User details are required.");
        }
        user.setUsername(Validator.username(user.getUsername()));
        user.setFullName(Validator.singleLine(user.getFullName(), 120, "Full name", true));
        user.setEmail(Validator.optionalEmail(user.getEmail()));
        if (user.getRole() == null) {
            throw new ValidationException("Role is required.");
        }
        PasswordUtil.PasswordHash passwordHash;
        try {
            Validator.strongPassword(password);
            passwordHash = PasswordUtil.hash(password);
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
        String now = LocalDateTime.now().toString();

        String sql = """
                INSERT INTO users(username, password_hash, salt, full_name, email, role, active,
                                  must_change_password, created_at, updated_at)
                VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, user.getUsername());
            statement.setString(2, passwordHash.hash());
            statement.setString(3, passwordHash.salt());
            statement.setString(4, user.getFullName());
            statement.setString(5, user.getEmail());
            statement.setString(6, user.getRole().name());
            statement.setBoolean(7, user.isActive());
            statement.setBoolean(8, mustChangePassword);
            statement.setString(9, now);
            statement.setString(10, now);
            statement.executeUpdate();
            try (ResultSet generated = statement.getGeneratedKeys()) {
                if (generated.next()) {
                    user.setId(generated.getLong(1));
                }
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique")) {
                throw new ValidationException("That username is already in use.");
            }
            throw e;
        }
        user.setMustChangePassword(mustChangePassword);
        user.setCreatedAt(LocalDateTime.parse(now));
        user.setUpdatedAt(LocalDateTime.parse(now));
        return user;
    }

    public List<User> listUsers() throws SQLException {
        List<User> users = new ArrayList<>();
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM users ORDER BY role, full_name COLLATE NOCASE");
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                users.add(mapUser(resultSet));
            }
        }
        return users;
    }

    public List<User> listActiveStaffAndAdmins() throws SQLException {
        List<User> users = new ArrayList<>();
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT * FROM users WHERE active = 1 AND role IN ('ADMIN', 'STAFF') ORDER BY full_name");
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                users.add(mapUser(resultSet));
            }
        }
        return users;
    }

    public User findById(long id) throws SQLException {
        if (id <= 0) {
            return null;
        }
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM users WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapUser(resultSet) : null;
            }
        }
    }

    public void updateUser(User user) throws SQLException, ValidationException {
        if (user == null || user.getId() <= 0) {
            throw new ValidationException("Select a valid user to update.");
        }
        User existing = findById(user.getId());
        if (existing == null) {
            throw new ValidationException("The selected user no longer exists.");
        }
        if (existing.getRole() == Role.ADMIN && existing.isActive()
                && (user.getRole() != Role.ADMIN || !user.isActive())
                && countActiveAdmins() <= 1) {
            throw new ValidationException("TraceDesk must keep at least one active administrator.");
        }
        user.setUsername(Validator.username(user.getUsername()));
        user.setFullName(Validator.singleLine(user.getFullName(), 120, "Full name", true));
        user.setEmail(Validator.optionalEmail(user.getEmail()));
        if (user.getRole() == null) {
            throw new ValidationException("Role is required.");
        }
        String sql = """
                UPDATE users SET username = ?, full_name = ?, email = ?, role = ?, active = ?, updated_at = ?
                WHERE id = ?
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.getUsername());
            statement.setString(2, user.getFullName());
            statement.setString(3, user.getEmail());
            statement.setString(4, user.getRole().name());
            statement.setBoolean(5, user.isActive());
            statement.setString(6, LocalDateTime.now().toString());
            statement.setLong(7, user.getId());
            if (statement.executeUpdate() != 1) {
                throw new ValidationException("The selected user no longer exists.");
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique")) {
                throw new ValidationException("That username is already in use.");
            }
            throw e;
        }
    }

    public void resetPassword(long userId, char[] newPassword) throws SQLException, ValidationException {
        if (findById(userId) == null) {
            throw new ValidationException("The selected user no longer exists.");
        }
        PasswordUtil.PasswordHash passwordHash;
        try {
            Validator.strongPassword(newPassword);
            passwordHash = PasswordUtil.hash(newPassword);
        } finally {
            if (newPassword != null) {
                Arrays.fill(newPassword, '\0');
            }
        }
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE users SET password_hash = ?, salt = ?, must_change_password = 1, updated_at = ? WHERE id = ?")) {
            statement.setString(1, passwordHash.hash());
            statement.setString(2, passwordHash.salt());
            statement.setString(3, LocalDateTime.now().toString());
            statement.setLong(4, userId);
            if (statement.executeUpdate() != 1) {
                throw new ValidationException("The selected user no longer exists.");
            }
        }
    }

    public void changePassword(User user, char[] currentPassword, char[] newPassword) throws SQLException, ValidationException {
        if (user == null || user.getId() <= 0) {
            throw new ValidationException("A valid signed-in user is required.");
        }
        User authenticated = authenticate(user.getUsername(), currentPassword);
        PasswordUtil.PasswordHash passwordHash;
        try {
            Validator.strongPassword(newPassword);
            if (matchesPassword(authenticated.getId(), newPassword)) {
                throw new ValidationException("The new password must be different from the current password.");
            }
            passwordHash = PasswordUtil.hash(newPassword);
        } finally {
            if (newPassword != null) {
                Arrays.fill(newPassword, '\0');
            }
        }
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE users SET password_hash = ?, salt = ?, must_change_password = 0, updated_at = ? WHERE id = ?")) {
            statement.setString(1, passwordHash.hash());
            statement.setString(2, passwordHash.salt());
            statement.setString(3, LocalDateTime.now().toString());
            statement.setLong(4, authenticated.getId());
            if (statement.executeUpdate() != 1) {
                throw new ValidationException("The signed-in user no longer exists.");
            }
        }
        user.setMustChangePassword(false);
    }

    private boolean matchesPassword(long userId, char[] candidate) throws SQLException {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT password_hash, salt FROM users WHERE id = ?")) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        && PasswordUtil.verify(candidate, resultSet.getString("password_hash"), resultSet.getString("salt"));
            }
        }
    }


    private long countActiveAdmins() throws SQLException {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND active = 1");
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getLong(1) : 0;
        }
    }

    private User mapUser(ResultSet resultSet) throws SQLException {
        User user = new User();
        user.setId(resultSet.getLong("id"));
        user.setUsername(resultSet.getString("username"));
        user.setFullName(resultSet.getString("full_name"));
        user.setEmail(resultSet.getString("email"));
        user.setRole(parseRole(resultSet.getString("role")));
        user.setActive(resultSet.getBoolean("active"));
        user.setMustChangePassword(resultSet.getBoolean("must_change_password"));
        user.setCreatedAt(parseDateTime(resultSet.getString("created_at")));
        user.setUpdatedAt(parseDateTime(resultSet.getString("updated_at")));
        return user;
    }

    private Role parseRole(String value) {
        if (value == null) {
            return Role.USER;
        }
        return switch (value.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "ADMIN", "ADMINISTRATOR" -> Role.ADMIN;
            case "STAFF" -> Role.STAFF;
            default -> Role.USER;
        };
    }

    private LocalDateTime parseDateTime(String value) {
        try {
            return value == null || value.isBlank() ? null : LocalDateTime.parse(value);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
