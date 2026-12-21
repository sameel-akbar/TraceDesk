package com.tracedesk.app;

import com.tracedesk.db.DatabaseManager;
import com.tracedesk.service.AuthService;
import com.tracedesk.service.AuthorizationService;
import com.tracedesk.service.BackupService;
import com.tracedesk.service.BackupThread;
import com.tracedesk.service.ExportService;
import com.tracedesk.service.ItemService;
import com.tracedesk.service.MatchService;
import com.tracedesk.service.NotificationDispatcher;
import com.tracedesk.service.NotificationMonitorThread;
import com.tracedesk.service.NotificationService;
import com.tracedesk.service.PhotoService;
import com.tracedesk.service.SettingsService;

public class ApplicationContext implements AutoCloseable {
    private final DatabaseManager databaseManager;
    private final AuthorizationService authorizationService;
    private final AuthService authService;
    private final SettingsService settingsService;
    private final PhotoService photoService;
    private final ItemService itemService;
    private final MatchService matchService;
    private final NotificationService notificationService;
    private final NotificationDispatcher notificationDispatcher;
    private final ExportService exportService;
    private final BackupService backupService;
    private BackupThread backupThread;
    private NotificationMonitorThread notificationMonitorThread;

    public ApplicationContext() throws Exception {
        databaseManager = new DatabaseManager();
        databaseManager.initialize();
        authorizationService = new AuthorizationService();
        authService = new AuthService(databaseManager);
        authService.ensureDefaultAdmin();
        settingsService = new SettingsService(databaseManager);
        photoService = new PhotoService();
        itemService = new ItemService(databaseManager, authorizationService);
        matchService = new MatchService();
        notificationService = new NotificationService(databaseManager);
        notificationDispatcher = new NotificationDispatcher(
                notificationService, authService, settingsService);
        exportService = new ExportService();
        backupService = new BackupService(databaseManager);
    }

    public void startBackgroundServices() {
        if (backupThread == null || !backupThread.isAlive()) {
            backupThread = new BackupThread(backupService, settingsService);
            backupThread.start();
        }
        if (notificationMonitorThread == null || !notificationMonitorThread.isAlive()) {
            notificationMonitorThread = new NotificationMonitorThread(
                    itemService, matchService, notificationDispatcher, settingsService);
            notificationMonitorThread.start();
        }
    }

    public DatabaseManager databaseManager() { return databaseManager; }
    public AuthorizationService authorizationService() { return authorizationService; }
    public AuthService authService() { return authService; }
    public SettingsService settingsService() { return settingsService; }
    public PhotoService photoService() { return photoService; }
    public ItemService itemService() { return itemService; }
    public MatchService matchService() { return matchService; }
    public NotificationService notificationService() { return notificationService; }
    public NotificationDispatcher notificationDispatcher() { return notificationDispatcher; }
    public ExportService exportService() { return exportService; }
    public BackupService backupService() { return backupService; }

    @Override
    public void close() {
        if (backupThread != null) backupThread.shutdown();
        if (notificationMonitorThread != null) notificationMonitorThread.shutdown();
        notificationDispatcher.close();
    }
}
