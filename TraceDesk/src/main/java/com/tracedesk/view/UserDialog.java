package com.tracedesk.view;

import com.tracedesk.model.Role;
import com.tracedesk.model.User;
import com.tracedesk.util.UiUtil;
import com.tracedesk.util.ValidationException;
import com.tracedesk.util.Validator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

@SuppressWarnings({"serial", "this-escape"})
public class UserDialog extends JDialog {
    private final User existing;
    private final JTextField usernameField = new JTextField(22);
    private final JTextField fullNameField = new JTextField(22);
    private final JTextField emailField = new JTextField(22);
    private final JComboBox<Role> roleBox = new JComboBox<>(Role.values());
    private final JCheckBox activeBox = new JCheckBox("Account enabled", true);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JPasswordField confirmField = new JPasswordField(22);
    private boolean approved;
    private User result;
    private char[] password;

    public UserDialog(Frame owner, User existing) {
        super(owner, existing == null ? "Create User" : "Edit User", true);
        this.existing = existing;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(createContent());
        loadExisting();
        pack();
        setMinimumSize(new Dimension(570, existing == null ? 520 : 410));
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.SURFACE);

        JPanel header = UiUtil.dialogHeader(
                existing == null ? "Create a TraceDesk account" : "Edit account details",
                existing == null
                        ? "Assign the account's identity, role, and initial password."
                        : "Update the account profile, role, or access status.");
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiUtil.CARD);
        form.setBorder(UiUtil.cardBorder(16, 18, 16, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 6, 7, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        addField(form, c, 0, "Username *", usernameField);
        addField(form, c, 1, "Full name *", fullNameField);
        addField(form, c, 2, "Email", emailField);
        addField(form, c, 3, "Role *", roleBox);
        addField(form, c, 4, "Status", activeBox);
        int row = 5;
        if (existing == null) {
            addField(form, c, row++, "Initial password *", passwordField);
            addField(form, c, row++, "Confirm password *", confirmField);
            JLabel hint = new JLabel("At least 8 characters with uppercase, lowercase, number, and symbol.");
            hint.setForeground(UiUtil.MUTED);
            hint.setFont(UiUtil.mediumFont(11));
            c.gridy = row;
            c.gridx = 1;
            c.weightx = 1;
            form.add(hint, c);
        }

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(UiUtil.SURFACE);
        center.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        center.add(form, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel buttons = UiUtil.dialogFooter();
        JButton cancel = new JButton("Cancel");
        JButton save = new JButton(existing == null ? "Create user" : "Save changes");
        UiUtil.styleSecondary(cancel);
        UiUtil.stylePrimary(save);
        buttons.add(cancel);
        buttons.add(save);
        root.add(buttons, BorderLayout.SOUTH);

        save.addActionListener(e -> approve());
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(save);
        return root;
    }

    private void loadExisting() {
        if (existing == null) {
            roleBox.setSelectedItem(Role.USER);
            return;
        }
        usernameField.setText(existing.getUsername());
        fullNameField.setText(existing.getFullName());
        emailField.setText(existing.getEmail());
        roleBox.setSelectedItem(existing.getRole());
        activeBox.setSelected(existing.isActive());
    }

    private void addField(JPanel panel, GridBagConstraints c, int row, String label, Component component) {
        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setFont(fieldLabel.getFont().deriveFont(Font.BOLD));
        fieldLabel.setForeground(UiUtil.TEXT);
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        panel.add(fieldLabel, c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(component, c);
    }

    private void approve() {
        char[] first = existing == null ? passwordField.getPassword() : null;
        char[] second = existing == null ? confirmField.getPassword() : null;
        try {
            String username = Validator.username(usernameField.getText());
            String fullName = Validator.singleLine(fullNameField.getText(), 120, "Full name", true);
            String email = Validator.optionalEmail(emailField.getText());
            Role role = (Role) roleBox.getSelectedItem();
            if (role == null) {
                throw new ValidationException("Role is required.");
            }

            if (existing == null) {
                if (!Arrays.equals(first, second)) {
                    throw new ValidationException("Password confirmation does not match.");
                }
                Validator.strongPassword(first);
            }

            User user = new User();
            if (existing != null) {
                user.setId(existing.getId());
                user.setMustChangePassword(existing.isMustChangePassword());
                user.setCreatedAt(existing.getCreatedAt());
                user.setUpdatedAt(existing.getUpdatedAt());
            }
            user.setUsername(username);
            user.setFullName(fullName);
            user.setEmail(email);
            user.setRole(role);
            user.setActive(activeBox.isSelected());
            result = user;
            password = first;
            first = null; // ownership passes to the service through getPassword()
            approved = true;
            dispose();
        } catch (ValidationException e) {
            UiUtil.showError(this, e);
        } finally {
            if (first != null) {
                Arrays.fill(first, '\0');
            }
            if (second != null) {
                Arrays.fill(second, '\0');
            }
        }
    }

    public boolean isApproved() {
        return approved;
    }

    public User getResult() {
        return result;
    }

    public char[] getPassword() {
        return password;
    }
}
