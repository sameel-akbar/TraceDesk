package com.tracedesk.service;

import com.tracedesk.util.AppPaths;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

public class PhotoService {
    private static final int MAX_WIDTH = 1200;
    private static final int MAX_HEIGHT = 900;
    private static final long MAX_SOURCE_BYTES = 12L * 1024L * 1024L;
    private static final long MAX_PIXELS = 25_000_000L;

    public String savePhoto(Path source, String recordKey) throws IOException {
        AppPaths.ensureDirectories();
        if (source == null) {
            return null;
        }
        Path normalized = source.toAbsolutePath().normalize();
        if (!Files.isRegularFile(normalized) || !Files.isReadable(normalized)) {
            throw new IOException("The selected image file does not exist or cannot be read.");
        }
        if (Files.size(normalized) > MAX_SOURCE_BYTES) {
            throw new IOException("The selected image is larger than 12 MB.");
        }
        BufferedImage original = ImageIO.read(normalized.toFile());
        validateImage(original);
        BufferedImage resized = resize(original, MAX_WIDTH, MAX_HEIGHT);
        Path destination = photoDestination(recordKey);
        if (!ImageIO.write(resized, "jpg", destination.toFile())) {
            throw new IOException("TraceDesk could not encode the selected image as JPEG.");
        }
        return AppPaths.relativeToRoot(destination);
    }

    public boolean isReadableImage(Path source) {
        try {
            if (source == null || !Files.isRegularFile(source) || Files.size(source) > MAX_SOURCE_BYTES) {
                return false;
            }
            BufferedImage image = ImageIO.read(source.toFile());
            validateImage(image);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    public ImageIcon loadThumbnail(String storedPath, int width, int height) {
        return loadThumbnail(AppPaths.resolveStoredPath(storedPath), width, height);
    }

    public ImageIcon loadThumbnail(Path path, int width, int height) {
        if (path == null || !Files.isRegularFile(path) || width <= 0 || height <= 0) {
            return null;
        }
        try {
            BufferedImage original = ImageIO.read(path.toFile());
            if (original == null) {
                return null;
            }
            double scale = Math.min((double) width / original.getWidth(),
                    (double) height / original.getHeight());
            int scaledWidth = Math.max(1, (int) Math.round(original.getWidth() * scale));
            int scaledHeight = Math.max(1, (int) Math.round(original.getHeight() * scale));
            Image scaled = original.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);
            return new ImageIcon(scaled);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public void deletePhoto(String storedPath) {
        Path path = AppPaths.resolveStoredPath(storedPath);
        if (path != null && path.startsWith(AppPaths.images())) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
                // A stale image should not prevent the main database operation.
            }
        }
    }

    private Path photoDestination(String recordKey) throws IOException {
        String safeId = recordKey == null ? "" : recordKey.replaceAll("[^A-Za-z0-9._-]", "_");
        if (safeId.isBlank()) {
            throw new IOException("The item does not have a valid record identifier.");
        }
        Path destination = AppPaths.images()
                .resolve(safeId + "-" + UUID.randomUUID() + ".jpg")
                .normalize();
        if (!destination.startsWith(AppPaths.images())) {
            throw new IOException("The image destination is invalid.");
        }
        return destination;
    }

    private void validateImage(BufferedImage image) throws IOException {
        if (image == null) {
            throw new IOException("The selected file is not a supported image.");
        }
        long pixels = (long) image.getWidth() * image.getHeight();
        if (pixels <= 0 || pixels > MAX_PIXELS) {
            throw new IOException("The selected image dimensions are too large.");
        }
    }

    private BufferedImage resize(BufferedImage original, int maxWidth, int maxHeight) {
        double scale = Math.min(1.0, Math.min((double) maxWidth / original.getWidth(),
                (double) maxHeight / original.getHeight()));
        int width = Math.max(1, (int) Math.round(original.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(original.getHeight() * scale));
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(java.awt.Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.drawImage(original, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }
}
