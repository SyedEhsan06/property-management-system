package com.pms.table;

import com.pms.model.Tenant;
import com.pms.util.DateUtils;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Table columns for the Renters list. */
public class RenterTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Name", "Phone", "Email", "City", "Occupation", "ID Number", "Added On"
    };

    private final List<Tenant> rows = new ArrayList<>();

    public void setRows(List<Tenant> renters) {
        rows.clear();
        rows.addAll(renters);
        fireTableDataChanged();
    }

    public Tenant getRowAt(int modelRow) {
        if (modelRow < 0 || modelRow >= rows.size()) {
            return null;
        }
        return rows.get(modelRow);
    }

    public List<Tenant> allRows() {
        return rows;
    }

    @Override
    public int getRowCount() {
        return rows.size();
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
    public Class<?> getColumnClass(int columnIndex) {
        return String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Tenant t = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> safe(t.getFullName());
            case 1 -> safe(t.getPhone());
            case 2 -> safe(t.getEmail());
            case 3 -> safe(t.getCity());
            case 4 -> safe(t.getOccupation());
            case 5 -> safe(t.getIdNumber());
            case 6 -> DateUtils.toDisplay(t.getCreatedDate());
            default -> "";
        };
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
