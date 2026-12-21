package com.tracedesk.service;

@SuppressWarnings("this-escape")
public class BackupThread extends Thread {
    private final BackupService backupService;
    private final SettingsService settingsService;
    private volatile boolean running = true;

    public BackupThread(BackupService backupService, SettingsService settingsService) {
        super("TraceDesk-Backup");
        this.backupService = backupService;
        this.settingsService = settingsService;
        setDaemon(true);
    }

    @Override
    public void run() {
        while (running && !isInterrupted()) {
            try {
                int seconds = settingsService.getIntInRange(
                        SettingsService.BACKUP_INTERVAL_SECONDS, 300, 60, 86_400);
                Thread.sleep(seconds * 1000L);
                if (running) {
                    backupService.createAutomaticBackup();
                }
            } catch (InterruptedException e) {
                interrupt();
                break;
            } catch (Exception e) {
                System.err.println("Automatic backup failed: " + e.getMessage());
            }
        }
    }

    public void shutdown() {
        running = false;
        interrupt();
    }
}
