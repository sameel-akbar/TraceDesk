package com.tracedesk.service;

import com.tracedesk.db.DatabaseManager;
import com.tracedesk.model.Claim;
import com.tracedesk.model.DashboardStats;
import com.tracedesk.model.FoundItem;
import com.tracedesk.model.Item;
import com.tracedesk.model.ItemStatus;
import com.tracedesk.model.ItemType;
import com.tracedesk.model.LostItem;
import com.tracedesk.model.Permission;
import com.tracedesk.model.SearchCriteria;
import com.tracedesk.model.User;
import com.tracedesk.util.ValidationException;
import com.tracedesk.util.Validator;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ItemService {
    private final DatabaseManager databaseManager;
    private final AuthorizationService authorizationService;

    public ItemService(DatabaseManager databaseManager, AuthorizationService authorizationService) {
        this.databaseManager = databaseManager;
        this.authorizationService = authorizationService;
    }

    public Item addItem(Item item, User actor) throws SQLException, ValidationException {
        authorizationService.require(actor, Permission.ADD_ITEM);
        if (item == null) {
            throw new ValidationException("Item details are required.");
        }
        validate(item);
        if (item.getRecordKey() == null || item.getRecordKey().isBlank()) {
            item.setRecordKey(UUID.randomUUID().toString());
        }
        item.setStatus(ItemStatus.OPEN);
        item.setReporterUserId(actor.getId());
        if (actor.getRole() == com.tracedesk.model.Role.USER) {
            item.setReporterName(actor.getFullName());
            if ((item.getContact() == null || item.getContact().isBlank()) && actor.getEmail() != null) {
                item.setContact(actor.getEmail());
            }
        }
        String now = LocalDateTime.now().toString();
        item.setCreatedAt(LocalDateTime.parse(now));
        item.setUpdatedAt(LocalDateTime.parse(now));

        String sql = """
                INSERT INTO items(record_key, type, name, category, description, location, event_date,
                                  reporter_name, contact, reporter_user_id, photo_path, status, created_at, updated_at)
                VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindItem(statement, item, now, now);
            statement.executeUpdate();
            try (ResultSet generated = statement.getGeneratedKeys()) {
                if (generated.next()) {
                    item.setId(generated.getLong(1));
                }
            }
        }
        return item;
    }

    public void updateItem(Item item, User actor) throws SQLException, ValidationException {
        if (item == null || item.getId() <= 0) {
            throw new ValidationException("Select a valid item to update.");
        }
        Item existing = getById(item.getId());
        if (existing == null) {
            throw new ValidationException("The selected item no longer exists.");
        }
        if (!authorizationService.canEdit(actor, existing)) {
            throw new SecurityException("You can only edit reports that you created.");
        }
        validate(item);
        if (actor.getRole() == com.tracedesk.model.Role.USER) {
            item.setReporterName(Validator.singleLine(actor.getFullName(), 120, "Reporter name", true));
        }
        item.setRecordKey(existing.getRecordKey());
        item.setStatus(existing.getStatus());
        item.setReporterUserId(existing.getReporterUserId());
        item.setCreatedAt(existing.getCreatedAt());
        item.setUpdatedAt(LocalDateTime.now());

        String sql = """
                UPDATE items SET type = ?, name = ?, category = ?, description = ?, location = ?, event_date = ?,
                                 reporter_name = ?, contact = ?, photo_path = ?, updated_at = ?
                WHERE id = ?
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, item.getType().name());
            statement.setString(2, item.getName());
            statement.setString(3, item.getCategory());
            statement.setString(4, item.getDescription());
            statement.setString(5, item.getLocation());
            statement.setString(6, item.getEventDate().toString());
            statement.setString(7, item.getReporterName());
            statement.setString(8, item.getContact());
            statement.setString(9, item.getPhotoPath());
            statement.setString(10, item.getUpdatedAt().toString());
            statement.setLong(11, item.getId());
            if (statement.executeUpdate() != 1) {
                throw new ValidationException("The selected item could not be updated because it no longer exists.");
            }
        }
    }

    public Item deleteItem(long id, User actor) throws SQLException {
        authorizationService.require(actor, Permission.DELETE_ITEM);
        if (id <= 0) {
            return null;
        }
        return databaseManager.transaction(connection -> {
            Item item;
            try (PreparedStatement select = connection.prepareStatement("SELECT * FROM items WHERE id = ?")) {
                select.setLong(1, id);
                try (ResultSet resultSet = select.executeQuery()) {
                    if (!resultSet.next()) {
                        return null;
                    }
                    item = mapItem(resultSet);
                }
            }
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM items WHERE id = ?")) {
                delete.setLong(1, id);
                delete.executeUpdate();
            }
            return item;
        });
    }

    public Item getById(long id) throws SQLException {
        if (id <= 0) {
            return null;
        }
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM items WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapItem(resultSet) : null;
            }
        }
    }

    public List<Item> search(SearchCriteria criteria, User actor) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM items WHERE 1=1");
        List<Object> parameters = new ArrayList<>();

        if (criteria != null) {
            if (criteria.keyword() != null && !criteria.keyword().isBlank()) {
                String rawKeyword = criteria.keyword().trim();
                if (rawKeyword.length() > 200) {
                    throw new IllegalArgumentException("Search text cannot exceed 200 characters.");
                }
                sql.append(" AND (LOWER(name) LIKE ? OR LOWER(description) LIKE ? OR LOWER(location) LIKE ? OR LOWER(reporter_name) LIKE ?)");
                String keyword = "%" + rawKeyword.toLowerCase(java.util.Locale.ROOT) + "%";
                parameters.add(keyword);
                parameters.add(keyword);
                parameters.add(keyword);
                parameters.add(keyword);
            }
            if (criteria.type() != null) {
                sql.append(" AND type = ?");
                parameters.add(criteria.type().name());
            }
            if (criteria.category() != null && !criteria.category().isBlank() && !"All categories".equals(criteria.category())) {
                sql.append(" AND category = ?");
                parameters.add(criteria.category());
            }
            if (criteria.status() != null) {
                sql.append(" AND status = ?");
                parameters.add(criteria.status().name());
            }
            if (criteria.myReportsOnly() && actor != null) {
                sql.append(" AND reporter_user_id = ?");
                parameters.add(actor.getId());
            }
        }
        sql.append(" ORDER BY updated_at DESC, id DESC");

        List<Item> items = new ArrayList<>();
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(mapItem(resultSet));
                }
            }
        }
        return items;
    }

    public List<Item> listAllItems() throws SQLException {
        return search(new SearchCriteria("", null, null, null, false), null);
    }

    public List<Item> listOpenItems() throws SQLException {
        return search(new SearchCriteria("", null, null, ItemStatus.OPEN, false), null);
    }

    public List<String> listCategories() throws SQLException {
        Set<String> categories = new LinkedHashSet<>();
        categories.add("Electronics");
        categories.add("Documents");
        categories.add("Personal");
        categories.add("Clothing");
        categories.add("Books");
        categories.add("Keys");
        categories.add("Bags");
        categories.add("Other");
        try (Connection connection = databaseManager.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT DISTINCT category FROM items ORDER BY category")) {
            while (resultSet.next()) {
                String category = resultSet.getString(1);
                if (category != null && !category.isBlank()) {
                    categories.add(category);
                }
            }
        }
        return new ArrayList<>(categories);
    }

    public DashboardStats getDashboardStats() throws SQLException {
        long total = scalar("SELECT COUNT(*) FROM items");
        long lost = scalar("SELECT COUNT(*) FROM items WHERE type = 'LOST'");
        long found = scalar("SELECT COUNT(*) FROM items WHERE type = 'FOUND'");
        long open = scalar("SELECT COUNT(*) FROM items WHERE status = 'OPEN'");
        long claimed = scalar("SELECT COUNT(*) FROM items WHERE status = 'CLAIMED'");
        long users = scalar("SELECT COUNT(*) FROM users WHERE active = 1");
        return new DashboardStats(total, lost, found, open, claimed, users);
    }

    public Claim claimItem(long itemId, Claim claim, User actor) throws SQLException, ValidationException {
        authorizationService.require(actor, Permission.CLAIM_ITEM);
        if (itemId <= 0 || claim == null) {
            throw new ValidationException("Valid claim details are required.");
        }
        claim.setClaimantName(Validator.singleLine(claim.getClaimantName(), 120, "Claimant name", true));
        claim.setClaimantContact(Validator.singleLine(
                claim.getClaimantContact(), 150, "Claimant contact", false));
        claim.setProof(Validator.maxLength(
                Validator.required(claim.getProof(), "Verification/proof"), 1000, "Verification/proof"));
        if (claim.getClaimDate() == null) {
            claim.setClaimDate(LocalDate.now());
        }
        Validator.claimDate(claim.getClaimDate());
        claim.setRecordKey(UUID.randomUUID().toString());
        claim.setCreatedByUserId(actor.getId());
        String now = LocalDateTime.now().toString();

        return databaseManager.transaction(connection -> {
            Item item;
            try (PreparedStatement select = connection.prepareStatement("SELECT * FROM items WHERE id = ?")) {
                select.setLong(1, itemId);
                try (ResultSet resultSet = select.executeQuery()) {
                    if (!resultSet.next()) {
                        throw new ValidationException("The selected item no longer exists.");
                    }
                    item = mapItem(resultSet);
                }
            }
            if (item.getStatus() != ItemStatus.OPEN) {
                throw new ValidationException("This item has already been claimed.");
            }

            String insertSql = """
                    INSERT INTO claims(record_key, item_id, claimant_name, claimant_contact, proof, claim_date,
                                       created_by_user_id, created_at, updated_at)
                    VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """;
            try (PreparedStatement insert = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                insert.setString(1, claim.getRecordKey());
                insert.setLong(2, itemId);
                insert.setString(3, claim.getClaimantName());
                insert.setString(4, claim.getClaimantContact());
                insert.setString(5, claim.getProof());
                insert.setString(6, claim.getClaimDate().toString());
                insert.setLong(7, actor.getId());
                insert.setString(8, now);
                insert.setString(9, now);
                insert.executeUpdate();
                try (ResultSet generated = insert.getGeneratedKeys()) {
                    if (generated.next()) {
                        claim.setId(generated.getLong(1));
                    }
                }
            }
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE items SET status = 'CLAIMED', updated_at = ? WHERE id = ? AND status = 'OPEN'")) {
                update.setString(1, now);
                update.setLong(2, itemId);
                if (update.executeUpdate() != 1) {
                    throw new ValidationException("This item was claimed by another operation. Refresh and try again.");
                }
            }
            claim.setItemId(itemId);
            claim.setCreatedAt(LocalDateTime.parse(now));
            claim.setUpdatedAt(LocalDateTime.parse(now));
            return claim;
        });
    }

    public void reopenItem(long itemId, User actor) throws SQLException, ValidationException {
        authorizationService.require(actor, Permission.REOPEN_ITEM);
        if (itemId <= 0) {
            throw new ValidationException("Select a valid item to reopen.");
        }
        Item item = getById(itemId);
        if (item == null) {
            throw new ValidationException("The selected item no longer exists.");
        }
        if (item.getStatus() != ItemStatus.CLAIMED) {
            throw new ValidationException("Only claimed items can be reopened.");
        }
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE items SET status = 'OPEN', updated_at = ? WHERE id = ? AND status = 'CLAIMED'")) {
            statement.setString(1, LocalDateTime.now().toString());
            statement.setLong(2, itemId);
            if (statement.executeUpdate() != 1) {
                throw new ValidationException("The item could not be reopened because its status changed. Refresh and try again.");
            }
        }
    }

    public List<Claim> listClaimsForItem(long itemId) throws SQLException {
        List<Claim> claims = new ArrayList<>();
        String sql = """
                SELECT c.* FROM claims c
                WHERE c.item_id = ? ORDER BY c.created_at DESC
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, itemId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    claims.add(mapClaim(resultSet));
                }
            }
        }
        return claims;
    }

    private void validate(Item item) throws ValidationException {
        if (item.getType() == null) {
            throw new ValidationException("Item type is required.");
        }
        item.setName(Validator.singleLine(item.getName(), 120, "Item name", true));
        item.setCategory(Validator.singleLine(item.getCategory(), 80, "Category", true));
        item.setDescription(Validator.maxLength(item.getDescription(), 1000, "Description"));
        item.setLocation(Validator.singleLine(item.getLocation(), 150, "Location", true));
        item.setReporterName(Validator.singleLine(item.getReporterName(), 120, "Reporter name", true));
        item.setContact(Validator.singleLine(item.getContact(), 150, "Contact", false));
        Validator.eventDate(item.getEventDate());
    }

    private void bindItem(PreparedStatement statement, Item item, String createdAt, String updatedAt) throws SQLException {
        statement.setString(1, item.getRecordKey());
        statement.setString(2, item.getType().name());
        statement.setString(3, item.getName());
        statement.setString(4, item.getCategory());
        statement.setString(5, item.getDescription());
        statement.setString(6, item.getLocation());
        statement.setString(7, item.getEventDate().toString());
        statement.setString(8, item.getReporterName());
        statement.setString(9, item.getContact());
        if (item.getReporterUserId() == null) statement.setNull(10, Types.INTEGER); else statement.setLong(10, item.getReporterUserId());
        statement.setString(11, item.getPhotoPath());
        statement.setString(12, item.getStatus().name());
        statement.setString(13, createdAt);
        statement.setString(14, updatedAt);
    }

    private Item mapItem(ResultSet resultSet) throws SQLException {
        ItemType type = parseItemType(resultSet.getString("type"));
        Item item = type == ItemType.LOST ? new LostItem() : new FoundItem();
        item.setId(resultSet.getLong("id"));
        item.setRecordKey(resultSet.getString("record_key"));
        item.setName(resultSet.getString("name"));
        item.setCategory(resultSet.getString("category"));
        item.setDescription(resultSet.getString("description"));
        item.setLocation(resultSet.getString("location"));
        item.setEventDate(parseDate(resultSet.getString("event_date"), LocalDate.now()));
        item.setReporterName(resultSet.getString("reporter_name"));
        item.setContact(resultSet.getString("contact"));
        long reporterUserId = resultSet.getLong("reporter_user_id");
        item.setReporterUserId(resultSet.wasNull() ? null : reporterUserId);
        item.setPhotoPath(resultSet.getString("photo_path"));
        item.setStatus(parseItemStatus(resultSet.getString("status")));
        item.setCreatedAt(parseDateTime(resultSet.getString("created_at")));
        item.setUpdatedAt(parseDateTime(resultSet.getString("updated_at")));
        return item;
    }

    private Claim mapClaim(ResultSet resultSet) throws SQLException {
        Claim claim = new Claim();
        claim.setId(resultSet.getLong("id"));
        claim.setRecordKey(resultSet.getString("record_key"));
        claim.setItemId(resultSet.getLong("item_id"));
        claim.setClaimantName(resultSet.getString("claimant_name"));
        claim.setClaimantContact(resultSet.getString("claimant_contact"));
        claim.setProof(resultSet.getString("proof"));
        claim.setClaimDate(parseDate(resultSet.getString("claim_date"), LocalDate.now()));
        long createdBy = resultSet.getLong("created_by_user_id");
        claim.setCreatedByUserId(resultSet.wasNull() ? null : createdBy);
        claim.setCreatedAt(parseDateTime(resultSet.getString("created_at")));
        claim.setUpdatedAt(parseDateTime(resultSet.getString("updated_at")));
        return claim;
    }

    private ItemType parseItemType(String value) {
        return "FOUND".equalsIgnoreCase(value == null ? "" : value.trim())
                ? ItemType.FOUND : ItemType.LOST;
    }

    private ItemStatus parseItemStatus(String value) {
        return "CLAIMED".equalsIgnoreCase(value == null ? "" : value.trim())
                ? ItemStatus.CLAIMED : ItemStatus.OPEN;
    }

    private LocalDate parseDate(String value, LocalDate fallback) {
        try {
            return LocalDate.parse(value);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private LocalDateTime parseDateTime(String value) {
        try {
            return value == null || value.isBlank() ? null : LocalDateTime.parse(value);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private long scalar(String sql) throws SQLException {
        try (Connection connection = databaseManager.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            return resultSet.next() ? resultSet.getLong(1) : 0;
        }
    }

}
