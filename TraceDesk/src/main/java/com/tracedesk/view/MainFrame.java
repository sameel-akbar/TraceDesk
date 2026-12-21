package com.tracedesk.view;

import com.tracedesk.model.DashboardStats;
import com.tracedesk.model.Item;
import com.tracedesk.model.ItemStatus;
import com.tracedesk.model.ItemType;
import com.tracedesk.model.Permission;
import com.tracedesk.model.SearchCriteria;
import com.tracedesk.model.User;
import com.tracedesk.service.AuthorizationService;
import com.tracedesk.service.PhotoService;
import com.tracedesk.util.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

@SuppressWarnings({"serial", "this-escape"})
public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final User currentUser;
    private final ItemTableModel tableModel = new ItemTableModel();
    private final JTable itemTable = new JTable(tableModel);

    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> typeFilter = new JComboBox<>(new String[]{"All types", "Lost", "Found"});
    private final JComboBox<String> categoryFilter = new JComboBox<>(new String[]{"All categories"});
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"All statuses", "Open", "Claimed"});
    private final JCheckBox myReportsOnly = new JCheckBox("My reports only");
    private final JButton searchButton = new JButton("Search");
    private final JButton resetButton = new JButton("Reset");

    private final JButton addLostButton = new JButton("Report Lost");
    private final JButton addFoundButton = new JButton("Report Found");
    private final JButton editButton = new JButton("Edit");
    private final JButton detailsButton = new JButton("Details");
    private final JButton claimButton = new JButton("Claim");
    private final JButton reopenButton = new JButton("Reopen");
    private final JButton matchesButton = new JButton("Find Matches");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton exportCsvButton = new JButton("Export CSV");
    private final JButton exportReportButton = new JButton("Text Report");
    private final JButton backupButton = new JButton("Create Backup");
    private final JPanel dataActionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 5));

    private final JButton notificationsButton = new JButton("Notifications");
    private final JButton usersButton = new JButton("Users");
    private final JButton settingsButton = new JButton("Preferences");
    private final JButton changePasswordButton = new JButton("Password");
    private final JButton logoutButton = new JButton("Logout");

    private final JLabel totalValue = statValue();
    private final JLabel lostValue = statValue();
    private final JLabel foundValue = statValue();
    private final JLabel openValue = statValue();
    private final JLabel claimedValue = statValue();
    private final JLabel usersValue = statValue();

    private final JLabel previewImage = new JLabel("Select an item", SwingConstants.CENTER);
    private final JLabel previewTitle = new JLabel("No item selected");
    private final JLabel previewMeta = new JLabel(" ");
    private final JTextArea previewText = new JTextArea();
    private final JLabel statusLabel = new JLabel("Ready");

    public MainFrame(User currentUser) {
        super("TraceDesk - Campus Lost & Found");
        this.currentUser = currentUser;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 760));
        buildUi();
        setSize(new Dimension(1400, 860));
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.SURFACE);
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel workspace = new JPanel(new BorderLayout(0, 12));
        workspace.setOpaque(false);
        workspace.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        workspace.add(buildStats(), BorderLayout.NORTH);
        workspace.add(buildContent(), BorderLayout.CENTER);
        root.add(workspace, BorderLayout.CENTER);

        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(UiUtil.CARD);
        statusBar.setBorder(new CompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiUtil.BORDER),
                BorderFactory.createEmptyBorder(7, 16, 8, 16)));
        statusLabel.setForeground(UiUtil.MUTED);
        statusLabel.setFont(UiUtil.mediumFont(12));
        statusBar.add(statusLabel, BorderLayout.WEST);
        JLabel offline = new JLabel("© 2026 TraceDesk | All Rights Reserved");
        offline.setFont(UiUtil.semiboldFont(10.5f));
        offline.setForeground(UiUtil.BLUE);
        statusBar.add(offline, BorderLayout.EAST);
        root.add(statusBar, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setBackground(UiUtil.NAVY_DARK);
        header.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JPanel brandArea = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brandArea.setOpaque(false);

        JPanel branding = new JPanel(new GridLayout(2, 1, 0, 1));
        branding.setOpaque(false);
        JLabel title = new JLabel("TRACEDESK");
        title.setForeground(Color.WHITE);
        title.setFont(UiUtil.titleFont(20));
        JLabel subtitle = new JLabel("Campus Lost & Found Management Portal");
        subtitle.setForeground(new Color(204, 218, 233));
        subtitle.setFont(UiUtil.mediumFont(12));
        branding.add(title);
        branding.add(subtitle);
        brandArea.add(branding);

        JPanel account = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        account.setOpaque(false);
        JPanel identity = new JPanel(new GridLayout(2, 1, 0, 1));
        identity.setOpaque(false);
        identity.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 8));
        JLabel userLabel = new JLabel(currentUser.getFullName(), SwingConstants.RIGHT);
        userLabel.setForeground(Color.WHITE);
        userLabel.setFont(UiUtil.semiboldFont(12.5f));
        JLabel roleLabel = new JLabel(currentUser.getRole().getDisplayName(), SwingConstants.RIGHT);
        roleLabel.setForeground(new Color(186, 204, 223));
        roleLabel.setFont(UiUtil.mediumFont(11));
        identity.add(userLabel);
        identity.add(roleLabel);
        account.add(identity);

        for (JButton button : List.of(notificationsButton, usersButton, settingsButton,
                changePasswordButton, logoutButton)) {
            UiUtil.styleHeaderButton(button);
            account.add(button);
        }

        header.add(brandArea, BorderLayout.WEST);
        header.add(account, BorderLayout.EAST);
        return header;
    }

    private JPanel buildStats() {
        JPanel panel = new JPanel(new GridLayout(1, 6, 10, 0));
        panel.setOpaque(false);
        panel.add(statCard("TOTAL ITEMS", totalValue, UiUtil.BLUE));
        panel.add(statCard("LOST", lostValue, UiUtil.RED));
        panel.add(statCard("FOUND", foundValue, UiUtil.BLUE));
        panel.add(statCard("OPEN", openValue, UiUtil.BLUE));
        panel.add(statCard("CLAIMED", claimedValue, UiUtil.NAVY));
        panel.add(statCard("ACTIVE USERS", usersValue, UiUtil.BLUE));
        return panel;
    }

    private JPanel statCard(String label, JLabel value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(4, 3));
        card.setBackground(UiUtil.CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiUtil.BORDER),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 3, 0, 0, accent),
                        BorderFactory.createEmptyBorder(9, 12, 9, 12))));
        JLabel name = new JLabel(label, SwingConstants.LEFT);
        name.setForeground(UiUtil.MUTED);
        name.setFont(UiUtil.semiboldFont(10.5f));
        value.setForeground(accent);
        card.add(name, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    private JSplitPane buildContent() {
        JPanel records = new JPanel(new BorderLayout(0, 10));
        records.setOpaque(false);
        records.add(buildFilters(), BorderLayout.NORTH);

        JPanel listCard = new JPanel(new BorderLayout());
        listCard.setBackground(UiUtil.CARD);
        listCard.setBorder(BorderFactory.createLineBorder(UiUtil.BORDER));
        listCard.add(buildActions(), BorderLayout.NORTH);

        configureTable();
        JScrollPane tableScroll = new JScrollPane(itemTable);
        tableScroll.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiUtil.BORDER));
        tableScroll.getViewport().setBackground(UiUtil.CARD);
        listCard.add(tableScroll, BorderLayout.CENTER);
        records.add(listCard, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, records, buildPreview());
        split.setResizeWeight(0.77);
        split.setDividerLocation(960);
        split.setDividerSize(8);
        split.setContinuousLayout(true);
        split.setBorder(null);
        split.setBackground(UiUtil.SURFACE);
        split.setOpaque(false);
        return split;
    }

    private void configureTable() {
        itemTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        itemTable.setAutoCreateRowSorter(true);
        UiUtil.styleTable(itemTable);
        itemTable.setRowHeight(34);
        itemTable.getTableHeader().setPreferredSize(new Dimension(0, 36));
        itemTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        itemTable.getColumnModel().getColumn(1).setPreferredWidth(70);
        itemTable.getColumnModel().getColumn(2).setPreferredWidth(180);
        itemTable.getColumnModel().getColumn(4).setPreferredWidth(150);
        itemTable.getColumnModel().getColumn(6).setPreferredWidth(85);
        RecordCellRenderer renderer = new RecordCellRenderer();
        itemTable.setDefaultRenderer(Object.class, renderer);
        itemTable.setDefaultRenderer(Long.class, renderer);
    }

    private JPanel buildFilters() {
        JPanel filters = new JPanel(new BorderLayout(0, 10));
        filters.setBackground(UiUtil.CARD);
        filters.setBorder(UiUtil.cardBorder(11, 12, 11, 12));

        JPanel searchRow = new JPanel(new BorderLayout(10, 0));
        searchRow.setOpaque(false);
        JLabel label = new JLabel("Find records");
        label.setFont(UiUtil.semiboldFont(13));
        label.setForeground(UiUtil.NAVY_DARK);
        label.setPreferredSize(new Dimension(86, 34));
        searchField.setToolTipText("Search item name, description, location, or reporter");
        searchField.setPreferredSize(new Dimension(300, 36));

        JPanel searchButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        searchButtons.setOpaque(false);
        UiUtil.stylePrimary(searchButton);
        UiUtil.styleSecondary(resetButton);
        searchButtons.add(searchButton);
        searchButtons.add(resetButton);
        searchRow.add(label, BorderLayout.WEST);
        searchRow.add(searchField, BorderLayout.CENTER);
        searchRow.add(searchButtons, BorderLayout.EAST);

        JPanel optionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        optionRow.setOpaque(false);
        typeFilter.setPreferredSize(new Dimension(125, 34));
        categoryFilter.setPreferredSize(new Dimension(170, 34));
        statusFilter.setPreferredSize(new Dimension(140, 34));
        myReportsOnly.setOpaque(false);
        myReportsOnly.setForeground(UiUtil.TEXT);
        optionRow.add(UiUtil.fieldLabel("Type"));
        optionRow.add(typeFilter);
        optionRow.add(UiUtil.fieldLabel("Category"));
        optionRow.add(categoryFilter);
        optionRow.add(UiUtil.fieldLabel("Status"));
        optionRow.add(statusFilter);
        optionRow.add(myReportsOnly);

        filters.add(searchRow, BorderLayout.NORTH);
        filters.add(optionRow, BorderLayout.SOUTH);
        return filters;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new GridLayout(2, 1, 0, 0));
        actions.setBackground(UiUtil.CARD);

        JPanel itemActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 7));
        itemActions.setBackground(UiUtil.CARD);
        dataActionsPanel.setBackground(new Color(249, 250, 252));
        dataActionsPanel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiUtil.BORDER));

        UiUtil.styleDanger(addLostButton);
        UiUtil.stylePrimary(addFoundButton);
        UiUtil.styleSecondary(editButton);
        UiUtil.styleSecondary(detailsButton);
        UiUtil.stylePrimary(claimButton);
        UiUtil.styleSecondary(reopenButton);
        UiUtil.styleTeal(matchesButton);
        UiUtil.styleDanger(deleteButton);
        UiUtil.styleSecondary(exportCsvButton);
        UiUtil.styleSecondary(exportReportButton);
        UiUtil.styleSecondary(backupButton);

        itemActions.add(addLostButton);
        itemActions.add(addFoundButton);
        itemActions.add(editButton);
        itemActions.add(detailsButton);
        itemActions.add(claimButton);
        itemActions.add(reopenButton);
        itemActions.add(matchesButton);
        itemActions.add(deleteButton);

        dataActionsPanel.add(exportCsvButton);
        dataActionsPanel.add(exportReportButton);
        dataActionsPanel.add(backupButton);

        actions.add(itemActions);
        actions.add(dataActionsPanel);
        return actions;
    }

    private JPanel buildPreview() {
        JPanel preview = new JPanel(new BorderLayout(0, 12));
        preview.setBackground(UiUtil.CARD);
        preview.setBorder(UiUtil.cardBorder(14, 14, 14, 14));
        preview.setMinimumSize(new Dimension(300, 0));

        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 3));
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiUtil.BORDER));
        previewTitle.setFont(UiUtil.titleFont(17));
        previewTitle.setForeground(UiUtil.NAVY_DARK);
        previewMeta.setForeground(UiUtil.MUTED);
        previewMeta.setFont(UiUtil.mediumFont(11.5f));
        heading.add(previewTitle);
        heading.add(previewMeta);

        previewImage.setPreferredSize(new Dimension(300, 225));
        previewImage.setOpaque(true);
        previewImage.setBackground(new Color(248, 250, 252));
        previewImage.setForeground(UiUtil.MUTED);
        previewImage.setBorder(BorderFactory.createLineBorder(UiUtil.BORDER));

        previewText.setEditable(false);
        previewText.setLineWrap(true);
        previewText.setWrapStyleWord(true);
        previewText.setBackground(UiUtil.CARD);
        previewText.setForeground(UiUtil.TEXT);
        previewText.setFont(UiUtil.mediumFont(12.5f));
        JScrollPane textScroll = new JScrollPane(previewText);
        textScroll.setPreferredSize(new Dimension(300, 225));
        textScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(UiUtil.BORDER), "Item information"));

        preview.add(heading, BorderLayout.NORTH);
        preview.add(previewImage, BorderLayout.CENTER);
        preview.add(textScroll, BorderLayout.SOUTH);
        return preview;
    }

    private static JLabel statValue() {
        JLabel label = new JLabel("0", SwingConstants.LEFT);
        label.setFont(UiUtil.titleFont(25));
        return label;
    }

    public void configureForUser(AuthorizationService authorization) {
        usersButton.setVisible(authorization.has(currentUser, Permission.MANAGE_USERS));
        settingsButton.setVisible(authorization.has(currentUser, Permission.CONFIGURE_SETTINGS));
        claimButton.setVisible(authorization.has(currentUser, Permission.CLAIM_ITEM));
        reopenButton.setVisible(authorization.has(currentUser, Permission.REOPEN_ITEM));
        deleteButton.setVisible(authorization.has(currentUser, Permission.DELETE_ITEM));
        exportCsvButton.setVisible(authorization.has(currentUser, Permission.EXPORT_DATA));
        exportReportButton.setVisible(authorization.has(currentUser, Permission.EXPORT_DATA));
        backupButton.setVisible(authorization.has(currentUser, Permission.BACKUP_DATABASE));
        dataActionsPanel.setVisible(exportCsvButton.isVisible()
                || exportReportButton.isVisible() || backupButton.isVisible());
        myReportsOnly.setSelected(currentUser.getRole() == com.tracedesk.model.Role.USER);
    }

    public SearchCriteria getSearchCriteria() {
        ItemType type = switch (typeFilter.getSelectedIndex()) {
            case 1 -> ItemType.LOST;
            case 2 -> ItemType.FOUND;
            default -> null;
        };
        ItemStatus status = switch (statusFilter.getSelectedIndex()) {
            case 1 -> ItemStatus.OPEN;
            case 2 -> ItemStatus.CLAIMED;
            default -> null;
        };
        String category = categoryFilter.getSelectedIndex() <= 0
                ? null : String.valueOf(categoryFilter.getSelectedItem());
        return new SearchCriteria(searchField.getText(), type, category, status, myReportsOnly.isSelected());
    }

    public void resetFilters() {
        searchField.setText("");
        typeFilter.setSelectedIndex(0);
        categoryFilter.setSelectedIndex(0);
        statusFilter.setSelectedIndex(0);
        myReportsOnly.setSelected(currentUser.getRole() == com.tracedesk.model.Role.USER);
    }

    public void setCategories(List<String> categories) {
        Object selected = categoryFilter.getSelectedItem();
        categoryFilter.removeAllItems();
        categoryFilter.addItem("All categories");
        for (String category : categories) {
            categoryFilter.addItem(category);
        }
        if (selected != null) {
            categoryFilter.setSelectedItem(selected);
        }
        if (categoryFilter.getSelectedIndex() < 0) {
            categoryFilter.setSelectedIndex(0);
        }
    }

    public void setItems(List<Item> items) {
        Item selected = getSelectedItem();
        long selectedId = selected == null ? -1 : selected.getId();
        tableModel.setItems(items);
        statusLabel.setText(items.size() + " record(s) displayed");

        int modelRow = -1;
        if (selectedId > 0) {
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i).getId() == selectedId) {
                    modelRow = i;
                    break;
                }
            }
        }
        if (modelRow < 0 && !items.isEmpty()) {
            modelRow = 0;
        }
        if (modelRow >= 0) {
            int viewRow = itemTable.convertRowIndexToView(modelRow);
            if (viewRow >= 0) {
                itemTable.setRowSelectionInterval(viewRow, viewRow);
            }
        } else {
            itemTable.clearSelection();
        }
    }

    public Item getSelectedItem() {
        int viewRow = itemTable.getSelectedRow();
        return viewRow < 0 ? null : tableModel.getItemAt(itemTable.convertRowIndexToModel(viewRow));
    }

    public void updatePreview(Item item, PhotoService photoService) {
        if (item == null) {
            previewTitle.setText("No item selected");
            previewMeta.setText("Choose a record to see its details");
            previewImage.setIcon(null);
            previewImage.setText("No selection");
            previewText.setText("");
            return;
        }
        previewTitle.setText("#" + item.getId() + "  " + safe(item.getName()));
        previewMeta.setText(item.getType() + "  |  " + item.getStatus() + "  |  " + item.getCategory());
        var icon = photoService.loadThumbnail(item.getPhotoPath(), 260, 205);
        previewImage.setIcon(icon);
        previewImage.setText(icon == null ? "No photo available" : "");
        previewText.setText("Location: " + safe(item.getLocation())
                + "\nDate: " + item.getEventDate()
                + "\nReporter: " + safe(item.getReporterName())
                + "\nContact: " + displayOrDash(item.getContact())
                + "\n\nDescription\n" + displayOrDash(item.getDescription()));
        previewText.setCaretPosition(0);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String displayOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    public void setStats(DashboardStats stats) {
        totalValue.setText(Long.toString(stats.total()));
        lostValue.setText(Long.toString(stats.lost()));
        foundValue.setText(Long.toString(stats.found()));
        openValue.setText(Long.toString(stats.open()));
        claimedValue.setText(Long.toString(stats.claimed()));
        usersValue.setText(Long.toString(stats.users()));
    }

    public void setNotificationCount(int count) {
        notificationsButton.setText(count > 0 ? "Notifications  " + count : "Notifications");
        if (count > 0) {
            UiUtil.styleHeaderAttention(notificationsButton);
        } else {
            UiUtil.styleHeaderButton(notificationsButton);
        }
    }

    public void setStatusMessage(String message) {
        statusLabel.setText(message == null || message.isBlank() ? "Ready" : message);
    }

    public JTable getItemTable() { return itemTable; }
    public JTextField getSearchField() { return searchField; }
    public JButton getSearchButton() { return searchButton; }
    public JButton getResetButton() { return resetButton; }
    public JButton getAddLostButton() { return addLostButton; }
    public JButton getAddFoundButton() { return addFoundButton; }
    public JButton getEditButton() { return editButton; }
    public JButton getDetailsButton() { return detailsButton; }
    public JButton getClaimButton() { return claimButton; }
    public JButton getReopenButton() { return reopenButton; }
    public JButton getMatchesButton() { return matchesButton; }
    public JButton getDeleteButton() { return deleteButton; }
    public JButton getExportCsvButton() { return exportCsvButton; }
    public JButton getExportReportButton() { return exportReportButton; }
    public JButton getBackupButton() { return backupButton; }
    public JButton getNotificationsButton() { return notificationsButton; }
    public JButton getUsersButton() { return usersButton; }
    public JButton getSettingsButton() { return settingsButton; }
    public JButton getChangePasswordButton() { return changePasswordButton; }
    public JButton getLogoutButton() { return logoutButton; }

    private static final class RecordCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            Component component = super.getTableCellRendererComponent(
                    table, value, selected, focused, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 9, 0, 9));
            setFont(table.getFont());
            setHorizontalAlignment(column == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);

            if (selected) {
                setBackground(UiUtil.LIGHT_BLUE);
                setForeground(UiUtil.TEXT);
            } else {
                setBackground(row % 2 == 0 ? UiUtil.CARD : new Color(249, 250, 252));
                setForeground(UiUtil.TEXT);
                if (column == 1 && value instanceof ItemType type) {
                    setFont(table.getFont().deriveFont(Font.BOLD));
                    setForeground(type == ItemType.LOST ? UiUtil.RED : UiUtil.BLUE);
                } else if (column == 6 && value instanceof ItemStatus status) {
                    setFont(table.getFont().deriveFont(Font.BOLD));
                    setForeground(status == ItemStatus.OPEN ? UiUtil.BLUE : UiUtil.NAVY);
                }
            }
            return component;
        }
    }
}
