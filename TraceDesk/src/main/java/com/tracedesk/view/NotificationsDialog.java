package com.tracedesk.view;

import com.tracedesk.model.AppNotification;
import com.tracedesk.model.User;
import com.tracedesk.service.NotificationService;
import com.tracedesk.util.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"serial", "this-escape"})
public final class NotificationsDialog extends JDialog {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final NotificationService notificationService;
    private final User user;
    private final Runnable changedCallback;
    private final DefaultTableModel model;
    private final JTable table;
    private final JLabel summaryLabel = new JLabel("Loading notifications...");
    private List<AppNotification> rows = new ArrayList<>();

    public NotificationsDialog(Frame owner, NotificationService notificationService,
                               User user, Runnable changedCallback) {
        super(owner, "Notifications - TraceDesk", true);
        this.notificationService = java.util.Objects.requireNonNull(notificationService, "notificationService");
        this.user = java.util.Objects.requireNonNull(user, "user");
        this.changedCallback = changedCallback == null ? () -> { } : changedCallback;
        this.model = createModel();
        this.table = createTable(model);
        setContentPane(buildContent());
        setSize(1040, 560);
        setMinimumSize(new java.awt.Dimension(840, 450));
        setLocationRelativeTo(owner);
        refresh();
    }

    private DefaultTableModel createModel() {
        return new DefaultTableModel(new Object[]{"Status", "Type", "Title", "Message", "Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable createTable(DefaultTableModel tableModel) {
        JTable result = new JTable(tableModel);
        result.setAutoCreateRowSorter(true);
        result.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiUtil.styleTable(result);
        result.getColumnModel().getColumn(0).setPreferredWidth(75);
        result.getColumnModel().getColumn(1).setPreferredWidth(95);
        result.getColumnModel().getColumn(2).setPreferredWidth(170);
        result.getColumnModel().getColumn(3).setPreferredWidth(410);
        result.getColumnModel().getColumn(4).setPreferredWidth(135);
        result.getColumnModel().getColumn(0).setCellRenderer(new NotificationStatusRenderer());
        return result;
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.SURFACE);

        JPanel header = UiUtil.dialogHeader(
                "Notification center",
                "Local alerts for matches, claims, account activity, and system events.");

        summaryLabel.setForeground(UiUtil.MUTED);
        summaryLabel.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 0));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiUtil.BORDER));

        JPanel body = new JPanel(new BorderLayout(0, 9));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(18, 18, 10, 18));
        body.add(summaryLabel, BorderLayout.NORTH);
        body.add(scroll, BorderLayout.CENTER);

        JButton markSelected = new JButton("Mark selected read");
        JButton markAll = new JButton("Mark all read");
        JButton clearRead = new JButton("Clear read notifications");
        JButton close = new JButton("Close");
        UiUtil.stylePrimary(markSelected);
        UiUtil.styleSecondary(markAll);
        UiUtil.styleDanger(clearRead);
        UiUtil.stylePrimary(close);

        markSelected.addActionListener(e -> markSelected());
        markAll.addActionListener(e -> markAll());
        clearRead.addActionListener(e -> clearRead());
        close.addActionListener(e -> dispose());

        JPanel buttons = UiUtil.dialogFooter();
        buttons.add(markSelected);
        buttons.add(markAll);
        buttons.add(clearRead);
        buttons.add(close);

        root.add(header, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(close);
        return root;
    }

    private void refresh() {
        try {
            rows = notificationService.listForUser(user, 500);
            model.setRowCount(0);
            long unread = rows.stream().filter(notification -> !notification.isRead()).count();
            for (AppNotification notification : rows) {
                model.addRow(new Object[]{notification.isRead() ? "Read" : "Unread",
                        notification.getType(), safe(notification.getTitle()), safe(notification.getMessage()),
                        formatDate(notification.getCreatedAt())});
            }
            summaryLabel.setText(rows.size() + " notification(s) · " + unread + " unread");
            changedCallback.run();
        } catch (Exception e) {
            UiUtil.showError(this, e);
        }
    }

    private void markSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiUtil.showInfo(this, "Select a notification first.");
            return;
        }
        int row = table.convertRowIndexToModel(viewRow);
        if (row < 0 || row >= rows.size()) {
            return;
        }
        try {
            notificationService.markRead(rows.get(row).getId(), user);
            refresh();
        } catch (Exception e) {
            UiUtil.showError(this, e);
        }
    }

    private void markAll() {
        try {
            notificationService.markAllRead(user);
            refresh();
        } catch (Exception e) {
            UiUtil.showError(this, e);
        }
    }

    private void clearRead() {
        if (JOptionPane.showConfirmDialog(this,
                "Permanently remove all of your read notifications?",
                "Clear Notifications", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            notificationService.clearRead(user);
            refresh();
        } catch (Exception e) {
            UiUtil.showError(this, e);
        }
    }

    private String formatDate(LocalDateTime date) {
        return date == null ? "Unknown" : date.format(DATE_FORMAT);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private static final class NotificationStatusRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            Component component = super.getTableCellRendererComponent(source, value, selected, focused, row, column);
            setFont(getFont().deriveFont(Font.BOLD));
            if (!selected) {
                boolean unread = "Unread".equals(value);
                setForeground(unread ? UiUtil.BLUE_DARK : UiUtil.MUTED);
            }
            return component;
        }
    }
}
