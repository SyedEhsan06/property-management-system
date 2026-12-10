package com.pms.table;

import com.pms.model.Owner;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/** Table columns for the Owners list. */
public class OwnerTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
            "Name", "Phone", "Email", "City", "State", "ID Number", "Properties"
    };

    private final List<Owner> rows = new ArrayList<>();

    public void setRows(List<Owner> owners) {
        rows.clear();
        rows.addAll(owners);
        fireTableDataChanged();
    }

    public Owner getRowAt(int modelRow) {
        if (modelRow < 0 || modelRow >= rows.size()) {
            return null;
        }
        return rows.get(modelRow);
    }

    public List<Owner> allRows() {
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
        Owner o = rows.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> safe(o.getFullName());
            case 1 -> safe(o.getPhone());
            case 2 -> safe(o.getEmail());
            case 3 -> safe(o.getCity());
            case 4 -> safe(o.getState());
            case 5 -> safe(o.getIdNumber());
            case 6 -> o.getPropertyCount();
            default -> "";
        };
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
