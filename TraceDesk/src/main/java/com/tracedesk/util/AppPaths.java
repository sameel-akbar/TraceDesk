package com.tracedesk.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AppPaths {
    private static final Path ROOT = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
    private static final Path DATA = ROOT.resolve("data");
    private static final Path IMAGES = DATA.resolve("images");
    private static final Path BACKUPS = ROOT.resolve("backups");
    private static final Path EXPORTS = ROOT.resolve("exports");
    private static final Path DATABASE = DATA.resolve("tracedesk.db");

    private AppPaths() {
    }

    public static void ensureDirectories() throws IOException {
        Files.createDirectories(DATA);
        Files.createDirectories(IMAGES);
        Files.createDirectories(BACKUPS);
        Files.createDirectories(EXPORTS);
    }

    public static Path root() { return ROOT; }
    public static Path data() { return DATA; }
    public static Path images() { return IMAGES; }
    public static Path backups() { return BACKUPS; }
    public static Path exports() { return EXPORTS; }
    public static Path database() { return DATABASE; }

    public static String relativeToRoot(Path path) {
        return ROOT.relativize(path.toAbsolutePath().normalize()).toString().replace('\\', '/');
    }

    public static Path resolveStoredPath(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return null;
        }
        Path path = Path.of(storedPath);
        return path.isAbsolute() ? path.normalize() : ROOT.resolve(path).normalize();
    }
}
