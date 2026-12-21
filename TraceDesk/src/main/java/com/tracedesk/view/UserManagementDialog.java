package com.tracedesk.view;

import com.tracedesk.model.User;
import com.tracedesk.service.AuthService;
import com.tracedesk.util.UiUtil;
import com.tracedesk.util.ValidationException;
import com.tracedesk.util.Validator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@SuppressWarnings({"serial", "this-escape"})
public class UserManagementDialog extends JDialog {
    private final AuthService authService;
    private final DefaultTableModel model;
    private final JTable table;
    private final JLabel summaryLabel = new JLabel(" ");
    private List<User> users = new ArrayList<>();

    public UserManagementDialog(Frame owner, AuthService authService) {
        super(owner, "User and Role Management", true);
        this.authService = authService;
        model = new DefaultTableModel(
                new Object[]{"ID", "Username", "Full name", "Email", "Role", "Active"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        configureTable();
        setContentPane(createContent());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(980, 570);
        setMinimumSize(new Dimension(820, 470));
        setLocationRelativeTo(owner);
        refresh();
    }

    private void configureTable() {
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiUtil.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(45);
        table.getColumnModel().getColumn(4).setPreferredWidth(75);
        table.getColumnModel().getColumn(5).setPreferredWidth(65);
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.SURFACE);

        JPanel header = UiUtil.dialogHeader(
                "Accounts and role-based access",
                "Create accounts, assign roles, disable access, and reset temporary passwords.");
        root.add(header, BorderLayout.NORTH);

        JPanel tableCard = new JPanel(new BorderLayout(0, 8));
        tableCard.setBackground(UiUtil.CARD);
        tableCard.setBorder(UiUtil.cardBorder(12, 12, 10, 12));
        summaryLabel.setForeground(UiUtil.MUTED);
        tableCard.add(summaryLabel, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(UiUtil.SURFACE);
        center.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        center.add(tableCard, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel buttons = UiUtil.dialogFooter();
        JButton add = new JButton("Add user");
        JButton edit = new JButton("Edit selected");
        JButton reset = new JButton("Reset password");
        JButton refreshButton = new JButton("Refresh");
        JButton close = new JButton("Close");
        UiUtil.stylePrimary(add);
        UiUtil.styleSecondary(edit);
        UiUtil.styleWarning(reset);
        UiUtil.styleSecondary(refreshButton);
        UiUtil.styleSecondary(close);
        buttons.add(add);
        buttons.add(edit);
        buttons.add(reset);
        buttons.add(refreshButton);
        buttons.add(close);
        root.add(buttons, BorderLayout.SOUTH);

        add.addActionListener(e -> addUser());
        edit.addActionListener(e -> editUser());
        reset.addActionListener(e -> resetPassword());
        refreshButton.addActionListener(e -> refresh());
        close.addActionListener(e -> dispose());
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent event) {
                if (event.getClickCount() == 2) {
                    editUser();
                }
            }
        });
        return root;
    }

    private void refresh() {
        try {
            users = authService.listUsers();
            model.setRowCount(0);
            long active = 0;
            for (User user : users) {
                if (user.isActive()) {
                    active++;
                }
                model.addRow(new Object[]{user.getId(), user.getUsername(), user.getFullName(),
                        user.getEmail(), user.getRole(), user.isActive() ? "Yes" : "No"});
            }
            summaryLabel.setText(users.size() + " account(s) · " + active + " active");
        } catch (Exception e) {
            UiUtil.showError(this, e);
        }
    }

    private User selected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiUtil.showInfo(this, "Select a user first.");
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < users.size() ? users.get(modelRow) : null;
    }

    private void addUser() {
        UserDialog dialog = new UserDialog((Frame) getOwner(), null);
        dialog.setVisible(true);
        if (!dialog.isApproved()) {
            return;
        }
        char[] password = dialog.getPassword();
        try {
            authService.createUser(dialog.getResult(), password);
            UiUtil.showSuccess(this, "User account created successfully.");
            refresh();
        } catch (Exception e) {
            UiUtil.showError(this, e);
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    private void editUser() {
        User user = selected();
        if (user == null) {
            return;
        }
        UserDialog dialog = new UserDialog((Frame) getOwner(), user);
        dialog.setVisible(true);
        if (!dialog.isApproved()) {
            return;
        }
        try {
            authService.updateUser(dialog.getResult());
            UiUtil.showSuccess(this, "User account updated successfully.");
            refresh();
        } catch (Exception e) {
            UiUtil.showError(this, e);
        }
    }

    private void resetPassword() {
        User user = selected();
        if (user == null) {
            return;
        }
        JPanel panel = new JPanel(new GridLayout(0, 1, 4, 4));
        panel.setPreferredSize(new Dimension(350, 125));
        JPasswordField password = new JPasswordField();
        JPasswordField confirm = new JPasswordField();
        panel.add(new JLabel("New temporary password"));
        panel.add(password);
        panel.add(new JLabel("Confirm password"));
        panel.add(confirm);
        panel.add(new JLabel("8+ characters: uppercase, lowercase, number, symbol"));
        if (JOptionPane.showConfirmDialog(this, panel,
                "Reset Password for " + user.getUsername(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        char[] first = password.getPassword();
        char[] second = confirm.getPassword();
        try {
            if (!Arrays.equals(first, second)) {
                throw new ValidationException("Password confirmation does not match.");
            }
            Validator.strongPassword(first);
            authService.resetPassword(user.getId(), first);
            UiUtil.showSuccess(this, "Password reset. The user must change it at the next login.");
        } catch (Exception e) {
            UiUtil.showError(this, e);
        } finally {
            Arrays.fill(first, '\0');
            Arrays.fill(second, '\0');
        }
    }
}
