package com.tracedesk.view;

import com.tracedesk.util.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

@SuppressWarnings({"serial", "this-escape"})
public class LoginFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private final JTextField usernameField = new JTextField("admin", 22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final JCheckBox showPassword = new JCheckBox("Show password");
    private final JButton loginButton = new JButton("Sign in");
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.LEFT);
    private final char passwordEcho;
    private transient Runnable loginAction;

    public LoginFrame() {
        super("TraceDesk - Sign in");
        passwordEcho = passwordField.getEchoChar();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(780, 500));
        setResizable(false);
        buildUi();
        setLocationRelativeTo(null);
        getRootPane().setDefaultButton(loginButton);
        loginButton.addActionListener(e -> {
            if (loginAction != null) {
                loginAction.run();
            }
        });
        showPassword.addActionListener(e ->
                passwordField.setEchoChar(showPassword.isSelected() ? '\0' : passwordEcho));
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiUtil.CARD);
        root.add(buildBrandPanel(), BorderLayout.WEST);
        root.add(buildFormPanel(), BorderLayout.CENTER);
        setContentPane(root);
        pack();
    }

    private JPanel buildBrandPanel() {
        JPanel brand = new JPanel(new GridBagLayout());
        brand.setBackground(UiUtil.NAVY_DARK);
        brand.setPreferredSize(new Dimension(290, 500));
        brand.setBorder(BorderFactory.createEmptyBorder(44, 34, 44, 34));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;

        c.gridy++;
        c.insets = new Insets(22, 0, 0, 0);
        JLabel title = new JLabel("TRACEDESK");
        title.setForeground(Color.WHITE);
        title.setFont(UiUtil.titleFont(27));
        brand.add(title, c);

        c.gridy++;
        c.insets = new Insets(8, 0, 0, 0);
        c.fill = GridBagConstraints.HORIZONTAL;
        JLabel subtitle = new JLabel("<html>Campus Lost &amp; Found<br>Management Portal</html>");
        subtitle.setForeground(new Color(214, 225, 238));
        subtitle.setFont(UiUtil.mediumFont(14));
        brand.add(subtitle, c);

        c.gridy++;
        c.weighty = 1;
        brand.add(new JLabel(), c);
        return brand;
    }

    private JPanel buildFormPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(UiUtil.CARD);
        outer.setBorder(BorderFactory.createEmptyBorder(38, 52, 32, 52));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;

        JLabel heading = new JLabel("Welcome back");
        heading.setFont(UiUtil.titleFont(24));
        heading.setForeground(UiUtil.NAVY_DARK);
        form.add(heading, c);

        c.gridy++;
        c.insets = new Insets(7, 0, 25, 0);
        JLabel guidance = new JLabel("Sign in to access the offline portal");
        guidance.setForeground(UiUtil.MUTED);
        guidance.setFont(UiUtil.mediumFont(13));
        form.add(guidance, c);

        c.gridy++;
        c.insets = new Insets(0, 0, 7, 0);
        form.add(fieldLabel("Username"), c);

        c.gridy++;
        c.insets = new Insets(0, 0, 16, 0);
        usernameField.setPreferredSize(new Dimension(340, 38));
        form.add(usernameField, c);

        c.gridy++;
        c.insets = new Insets(0, 0, 7, 0);
        form.add(fieldLabel("Password"), c);

        c.gridy++;
        c.insets = new Insets(0, 0, 8, 0);
        passwordField.setPreferredSize(new Dimension(340, 38));
        form.add(passwordField, c);

        c.gridy++;
        c.insets = new Insets(0, 0, 20, 0);
        showPassword.setOpaque(false);
        showPassword.setForeground(UiUtil.MUTED);
        form.add(showPassword, c);

        c.gridy++;
        c.insets = new Insets(0, 0, 8, 0);
        UiUtil.stylePrimary(loginButton);
        loginButton.setPreferredSize(new Dimension(340, 40));
        form.add(loginButton, c);

        c.gridy++;
        c.insets = new Insets(2, 0, 0, 0);
        statusLabel.setForeground(UiUtil.RED);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD));
        form.add(statusLabel, c);

        c.gridy++;
        c.insets = new Insets(26, 0, 0, 0);
        JLabel hint = new JLabel("", SwingConstants.LEFT);
        hint.setForeground(UiUtil.MUTED);
        hint.setFont(UiUtil.mediumFont(11.5f));
        form.add(hint, c);

        outer.add(form);
        return outer;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = UiUtil.fieldLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    public String getUsername() {
        return usernameField.getText().trim();
    }

    public char[] getPassword() {
        return passwordField.getPassword();
    }

    public void setLoginAction(Runnable loginAction) {
        this.loginAction = loginAction;
    }

    public void setBusy(boolean busy, String message) {
        loginButton.setEnabled(!busy);
        usernameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        showPassword.setEnabled(!busy);
        loginButton.setText(busy ? "Signing in..." : "Sign in securely");
        statusLabel.setText(message == null || message.isBlank() ? " " : message);
    }

    public void clearPassword() {
        passwordField.setText("");
        passwordField.requestFocusInWindow();
    }
}
