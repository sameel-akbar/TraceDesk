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
import javax.swing.JPanel;
import javax.swing.JPasswordField;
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
public class ChangePasswordDialog extends JDialog {
    private final JPasswordField currentField = new JPasswordField(24);
    private final JPasswordField newField = new JPasswordField(24);
    private final JPasswordField confirmField = new JPasswordField(24);
    private boolean changed;

    public ChangePasswordDialog(Frame owner, AuthService authService, User user, boolean required) {
        super(owner, required ? "Change Initial Password" : "Change Password", true);
        setDefaultCloseOperation(required ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        setContentPane(createContent(authService, user, required));
        pack();
        setMinimumSize(new Dimension(570, 385));
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private JPanel createContent(AuthService authService, User user, boolean required) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.SURFACE);

        JPanel header = UiUtil.dialogHeader(
                required ? "Secure your administrator account" : "Change your password",
                required
                        ? "Replace the temporary default password before entering TraceDesk."
                        : "Use a strong password that you do not reuse elsewhere.");
        root.add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiUtil.CARD);
        form.setBorder(UiUtil.cardBorder(16, 18, 16, 18));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(7, 6, 7, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        addField(form, c, 0, "Current password *", currentField);
        addField(form, c, 1, "New password *", newField);
        addField(form, c, 2, "Confirm new password *", confirmField);
        JLabel note = new JLabel("At least 8 characters with uppercase, lowercase, number, and symbol.");
        note.setForeground(UiUtil.MUTED);
        note.setFont(UiUtil.mediumFont(11));
        c.gridy = 3;
        c.gridx = 1;
        c.weightx = 1;
        form.add(note, c);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(UiUtil.SURFACE);
        center.setBorder(BorderFactory.createEmptyBorder(16, 16, 12, 16));
        center.add(form, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);

        JPanel buttons = UiUtil.dialogFooter();
        JButton cancel = new JButton("Cancel");
        JButton save = new JButton("Change password");
        cancel.setEnabled(!required);
        UiUtil.styleSecondary(cancel);
        UiUtil.stylePrimary(save);
        buttons.add(cancel);
        buttons.add(save);
        root.add(buttons, BorderLayout.SOUTH);

        save.addActionListener(e -> changePassword(authService, user));
        cancel.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(save);
        return root;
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

    private void changePassword(AuthService authService, User user) {
        char[] current = currentField.getPassword();
        char[] next = newField.getPassword();
        char[] confirm = confirmField.getPassword();
        try {
            if (!Arrays.equals(next, confirm)) {
                throw new ValidationException("New password and confirmation do not match.");
            }
            Validator.strongPassword(next);
            authService.changePassword(user, current, next);
            changed = true;
            UiUtil.showSuccess(this, "Password changed successfully.");
            dispose();
        } catch (Exception e) {
            UiUtil.showError(this, e);
        } finally {
            Arrays.fill(current, '\0');
            Arrays.fill(next, '\0');
            Arrays.fill(confirm, '\0');
            currentField.setText("");
            newField.setText("");
            confirmField.setText("");
        }
    }

    public boolean isChanged() {
        return changed;
    }
}
