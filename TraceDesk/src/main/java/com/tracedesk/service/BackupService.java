package com.tracedesk.service;

import com.tracedesk.db.DatabaseManager;
import com.tracedesk.util.AppPaths;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class BackupService {
    private final DatabaseManager databaseManager;

    public BackupService(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Path createAutomaticBackup() throws SQLException, IOException {
        return createBackup(AppPaths.backups().resolve("auto-backup.zip"));
    }

    public Path createTimestampedBackup(Path directory) throws SQLException, IOException {
        if (directory == null) {
            throw new IOException("Select a valid backup folder.");
        }
        Files.createDirectories(directory);
        String name = "tracedesk-backup-" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".zip";
        return createBackup(directory.resolve(name));
    }

    public synchronized Path createBackup(Path destination) throws SQLException, IOException {
        if (destination == null) {
            throw new IOException("A backup destination is required.");
        }
        Path absoluteDestination = destination.toAbsolutePath().normalize();
        Path parent = absoluteDestination.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Path snapshot = Files.createTempFile(AppPaths.data(), "tracedesk-snapshot-", ".db");
        Files.deleteIfExists(snapshot);
        String escaped = snapshot.toAbsolutePath().toString().replace("'", "''");
        try (Connection connection = databaseManager.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("VACUUM INTO '" + escaped + "'");
        }

        Path temporaryZip = Files.createTempFile(parent == null ? AppPaths.backups() : parent,
                ".tracedesk-backup-", ".zip.part");
        try {
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(temporaryZip))) {
                addFile(zip, snapshot, "tracedesk.db");
                if (Files.exists(AppPaths.images())) {
                    try (var stream = Files.walk(AppPaths.images())) {
                        stream.filter(Files::isRegularFile).forEach(path -> {
                            try {
                                String name = "images/" + AppPaths.images().relativize(path)
                                        .toString().replace('\\', '/');
                                addFile(zip, path, name);
                            } catch (IOException e) {
                                throw new BackupRuntimeException(e);
                            }
                        });
                    } catch (BackupRuntimeException e) {
                        throw (IOException) e.getCause();
                    }
                }
            }
            try {
                Files.move(temporaryZip, absoluteDestination,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(temporaryZip, absoluteDestination, StandardCopyOption.REPLACE_EXISTING);
            }
            return absoluteDestination;
        } finally {
            Files.deleteIfExists(snapshot);
            Files.deleteIfExists(temporaryZip);
        }
    }

    private void addFile(ZipOutputStream zip, Path file, String entryName) throws IOException {
        zip.putNextEntry(new ZipEntry(entryName));
        try (InputStream input = Files.newInputStream(file)) {
            input.transferTo(zip);
        }
        zip.closeEntry();
    }

    @SuppressWarnings("serial")
    private static final class BackupRuntimeException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        private BackupRuntimeException(IOException cause) {
            super(cause);
        }
    }
}
