package com.tracedesk.view;

import com.tracedesk.model.Item;
import com.tracedesk.model.ItemStatus;
import com.tracedesk.model.ItemType;

import javax.swing.table.AbstractTableModel;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("serial")
public final class ItemTableModel extends AbstractTableModel {
    private static final long serialVersionUID = 1L;
    private static final String[] COLUMNS = {
            "ID", "Type", "Item", "Category", "Location", "Date", "Status", "Reporter"
    };

    private transient List<Item> items = new ArrayList<>();

    public void setItems(List<Item> items) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
        fireTableDataChanged();
    }

    public Item getItemAt(int row) {
        return row >= 0 && row < items.size() ? items.get(row) : null;
    }

    public List<Item> getItems() {
        return List.copyOf(items);
    }

    @Override
    public int getRowCount() {
        return items.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Item item = items.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> item.getId();
            case 1 -> item.getType();
            case 2 -> item.getName();
            case 3 -> item.getCategory();
            case 4 -> item.getLocation();
            case 5 -> item.getEventDate();
            case 6 -> item.getStatus();
            case 7 -> item.getReporterName();
            default -> "";
        };
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case 0 -> Long.class;
            case 1 -> ItemType.class;
            case 2, 3, 4, 7 -> String.class;
            case 5 -> LocalDate.class;
            case 6 -> ItemStatus.class;
            default -> Object.class;
        };
    }
}
