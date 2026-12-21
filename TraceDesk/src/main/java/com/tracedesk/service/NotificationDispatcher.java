package com.tracedesk.service;

import com.tracedesk.model.NotificationType;
import com.tracedesk.model.User;
import com.tracedesk.util.UiUtil;

import java.awt.AWTException;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.sql.SQLException;

/** Creates local notifications and optionally mirrors them to the operating-system tray. */
@SuppressWarnings("this-escape")
public class NotificationDispatcher implements AutoCloseable {
    private final NotificationService notificationService;
    private final AuthService authService;
    private final SettingsService settingsService;
    private TrayIcon trayIcon;

    public NotificationDispatcher(NotificationService notificationService, AuthService authService,
                                  SettingsService settingsService) {
        this.notificationService = notificationService;
        this.authService = authService;
        this.settingsService = settingsService;
        refreshTrayRegistration();
    }

    public boolean notifyUser(Long userId, String title, String message, NotificationType type,
                              Long relatedItemId, String dedupeKey) throws SQLException {
        boolean created = notificationService.createIfAbsent(
                userId, title, message, type, relatedItemId, dedupeKey);
        if (created) {
            displayTray(title, message);
        }
        return created;
    }

    public void notifyStaff(String title, String message, NotificationType type, Long relatedItemId,
                            String dedupeKeyPrefix) throws SQLException {
        for (User user : authService.listActiveStaffAndAdmins()) {
            notifyUser(user.getId(), title, message, type, relatedItemId,
                    dedupeKeyPrefix == null ? null : dedupeKeyPrefix + ":" + user.getId());
        }
    }

    public synchronized void refreshTrayRegistration() {
        boolean enabled = settingsService.getBoolean(SettingsService.SYSTEM_TRAY, true);
        if (!enabled || !SystemTray.isSupported()) {
            removeTrayIcon();
            return;
        }
        if (trayIcon != null) {
            return;
        }
        try {
            trayIcon = new TrayIcon(createTrayImage(), "TraceDesk");
            trayIcon.setImageAutoSize(true);
            SystemTray.getSystemTray().add(trayIcon);
        } catch (AWTException | RuntimeException ignored) {
            trayIcon = null;
        }
    }

    private void displayTray(String title, String message) {
        if (!settingsService.getBoolean(SettingsService.SYSTEM_TRAY, true)) {
            return;
        }
        if (trayIcon == null) {
            refreshTrayRegistration();
        }
        if (trayIcon != null) {
            trayIcon.displayMessage(title, message, TrayIcon.MessageType.INFO);
        }
    }

    private BufferedImage createTrayImage() {
        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(UiUtil.BLUE);
            graphics.fillRoundRect(1, 1, 30, 30, 9, 9);
            graphics.setColor(Color.WHITE);
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
            graphics.drawString("T", 9, 23);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private synchronized void removeTrayIcon() {
        if (trayIcon != null && SystemTray.isSupported()) {
            try {
                SystemTray.getSystemTray().remove(trayIcon);
            } catch (RuntimeException ignored) {
                // The desktop environment may already have removed it.
            }
        }
        trayIcon = null;
    }

    @Override
    public void close() {
        removeTrayIcon();
    }
}
