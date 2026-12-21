package com.tracedesk.service;

import com.tracedesk.model.Item;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Writes user-selected item records to portable UTF-8 report files. */
public class ExportService implements Exportable {
    @Override
    public void exportCsv(List<Item> items, Path destination) throws IOException {
        Path output = prepare(items, destination);
        try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            writer.write("ID,Type,Name,Category,Description,Location,Date,Reporter,Contact,Status,Photo");
            writer.newLine();
            for (Item item : items) {
                writer.write(String.join(",",
                        csv(Long.toString(item.getId())),
                        csv(item.getType() == null ? "" : item.getType().name()),
                        csv(item.getName()),
                        csv(item.getCategory()),
                        csv(item.getDescription()),
                        csv(item.getLocation()),
                        csv(item.getEventDate() == null ? "" : item.getEventDate().toString()),
                        csv(item.getReporterName()),
                        csv(item.getContact()),
                        csv(item.getStatus() == null ? "" : item.getStatus().name()),
                        csv(item.getPhotoPath())));
                writer.newLine();
            }
        }
    }

    @Override
    public void exportTextReport(List<Item> items, Path destination) throws IOException {
        Path output = prepare(items, destination);
        try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            writer.write("TRACEDESK - CAMPUS LOST & FOUND REPORT");
            writer.newLine();
            writer.write("Generated: " + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
            writer.newLine();
            writer.write("Records: " + items.size());
            writer.newLine();
            writer.write("=".repeat(78));
            writer.newLine();
            for (Item item : items) {
                writer.write("#" + item.getId() + " | " + safe(item.getType()) + " | " + safe(item.getStatus()));
                writer.newLine();
                writer.write("Item: " + safe(item.getName()) + " (" + safe(item.getCategory()) + ")");
                writer.newLine();
                writer.write("Location/Date: " + safe(item.getLocation()) + " / " + safe(item.getEventDate()));
                writer.newLine();
                writer.write("Reporter: " + safe(item.getReporterName()) + " | " + safe(item.getContact()));
                writer.newLine();
                writer.write("Description: " + safe(item.getDescription()));
                writer.newLine();
                if (item.getPhotoPath() != null && !item.getPhotoPath().isBlank()) {
                    writer.write("Photo: " + item.getPhotoPath());
                    writer.newLine();
                }
                writer.write("-".repeat(78));
                writer.newLine();
            }
        }
    }

    private Path prepare(List<Item> items, Path destination) throws IOException {
        if (items == null) {
            throw new IOException("There are no records to export.");
        }
        if (destination == null) {
            throw new IOException("Choose a valid export destination.");
        }
        Path output = destination.toAbsolutePath().normalize();
        Path parent = output.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        if (Files.exists(output) && Files.isDirectory(output)) {
            throw new IOException("The selected export destination is a folder, not a file.");
        }
        return output;
    }

    private String safe(Object value) {
        return value == null ? "" : value.toString().replace('\r', ' ').replace('\n', ' ');
    }

    private String csv(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && (safe.charAt(0) == '=' || safe.charAt(0) == '+'
                || safe.charAt(0) == '-' || safe.charAt(0) == '@'
                || safe.charAt(0) == '\t' || safe.charAt(0) == '\r')) {
            safe = "'" + safe;
        }
        return '"' + safe.replace("\"", "\"\"") + '"';
    }
}
