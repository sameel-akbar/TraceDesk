package com.tracedesk.view;

import com.tracedesk.service.SettingsService;
import com.tracedesk.util.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Local-only application preferences. */
@SuppressWarnings({"serial", "this-escape"})
public class SettingsDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    private final SettingsService settingsService;
    private final Runnable settingsChanged;
    private final JCheckBox systemTray = new JCheckBox("Show Windows/system-tray notifications");
    private final JSpinner matchInterval = new JSpinner(new SpinnerNumberModel(60, 30, 3600, 10));
    private final JSpinner backupInterval = new JSpinner(new SpinnerNumberModel(300, 60, 86400, 60));

    public SettingsDialog(Frame owner, SettingsService settingsService, Runnable settingsChanged) {
        super(owner, "TraceDesk Preferences", true);
        this.settingsService = settingsService;
        this.settingsChanged = settingsChanged == null ? () -> { } : settingsChanged;
        buildUi();
        loadSettings();
        setMinimumSize(new Dimension(610, 410));
        setSize(650, 450);
        setLocationRelativeTo(owner);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UiUtil.SURFACE);

        JPanel header = UiUtil.dialogHeader(
                "Application Preferences",
                "Configure local notifications and background maintenance.");

        JPanel content = new JPanel(new GridBagLayout());
        content.setBackground(UiUtil.CARD);
        content.setBorder(UiUtil.cardBorder(20, 22, 20, 22));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 8, 8, 8);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.weightx = 1;
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;

        JLabel localTitle = new JLabel("Offline background services");
        localTitle.setFont(UiUtil.titleFont(16));
        localTitle.setForeground(UiUtil.NAVY_DARK);
        content.add(localTitle, c);

        c.gridy++;
        systemTray.setOpaque(false);
        content.add(systemTray, c);

        c.gridwidth = 1;
        c.gridy++;
        c.weightx = 0;
        content.add(label("Match check interval"), c);
        c.gridx = 1;
        c.weightx = 1;
        content.add(withUnit(matchInterval, "seconds"), c);

        c.gridx = 0;
        c.gridy++;
        c.weightx = 0;
        content.add(label("Automatic backup interval"), c);
        c.gridx = 1;
        c.weightx = 1;
        content.add(withUnit(backupInterval, "seconds"), c);

        c.gridx = 0;
        c.gridy++;
        c.gridwidth = 2;
        JLabel note = new JLabel("");
        note.setForeground(UiUtil.MUTED);
        note.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        content.add(note, c);

        JPanel contentWrap = new JPanel(new BorderLayout());
        contentWrap.setOpaque(false);
        contentWrap.setBorder(BorderFactory.createEmptyBorder(18, 18, 12, 18));
        contentWrap.add(content, BorderLayout.CENTER);

        JButton defaults = new JButton("Restore defaults");
        JButton close = new JButton("Close");
        JButton save = new JButton("Save preferences");
        UiUtil.styleSecondary(defaults);
        UiUtil.styleSecondary(close);
        UiUtil.stylePrimary(save);

        JPanel buttons = UiUtil.dialogFooter();
        buttons.add(defaults);
        buttons.add(close);
        buttons.add(save);

        root.add(header, BorderLayout.NORTH);
        root.add(contentWrap, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(save);

        defaults.addActionListener(e -> restoreDefaults());
        close.addActionListener(e -> dispose());
        save.addActionListener(e -> saveSettings());
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        label.setForeground(UiUtil.TEXT);
        return label;
    }

    private JPanel withUnit(JSpinner spinner, String unit) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        spinner.setPreferredSize(new Dimension(130, 32));
        panel.add(spinner);
        JLabel unitLabel = new JLabel(unit, SwingConstants.LEFT);
        unitLabel.setForeground(UiUtil.MUTED);
        panel.add(unitLabel);
        return panel;
    }

    private void loadSettings() {
        SettingsService.GeneralSettings settings = settingsService.generalSettings();
        systemTray.setSelected(settings.systemTrayEnabled());
        matchInterval.setValue(settings.matchIntervalSeconds());
        backupInterval.setValue(settings.backupIntervalSeconds());
    }

    private void restoreDefaults() {
        systemTray.setSelected(true);
        matchInterval.setValue(60);
        backupInterval.setValue(300);
    }

    private void saveSettings() {
        try {
            SettingsService.GeneralSettings settings = new SettingsService.GeneralSettings(
                    systemTray.isSelected(),
                    ((Number) matchInterval.getValue()).intValue(),
                    ((Number) backupInterval.getValue()).intValue());
            settingsService.saveGeneralSettings(settings);
            settingsChanged.run();
            UiUtil.showSuccess(this, "Preferences saved successfully.");
            dispose();
        } catch (Exception e) {
            UiUtil.showError(this, e);
        }
    }
}
