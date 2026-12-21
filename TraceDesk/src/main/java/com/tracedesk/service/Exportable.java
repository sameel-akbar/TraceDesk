package com.tracedesk.service;

import com.tracedesk.model.Item;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface Exportable {
    void exportCsv(List<Item> items, Path destination) throws IOException;

    void exportTextReport(List<Item> items, Path destination) throws IOException;
}
